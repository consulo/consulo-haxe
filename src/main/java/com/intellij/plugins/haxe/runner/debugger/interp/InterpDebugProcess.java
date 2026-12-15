/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.runner.debugger.interp;

import com.intellij.plugins.haxe.runner.debugger.dap.ide.PsiResolvedSmartStepHandler;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.HaxeDapDebugProcess;
import consulo.execution.debug.step.XSmartStepIntoHandler;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.execution.debugger.dap.protocol.event.StoppedEvent;
import consulo.execution.debugger.dap.protocol.StackTraceResult;
import consulo.execution.debugger.dap.protocol.StackTraceArguments;
import consulo.execution.debugger.dap.protocol.StackFrame;
import consulo.execution.debugger.dap.protocol.Breakpoint;
import com.intellij.plugins.haxe.runner.debugger.dap.HaxeSourceMappingDAP;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapSourceResolver;
import com.intellij.plugins.haxe.runner.debugger.dap.transport.DapConnection;
import com.intellij.plugins.haxe.runner.debugger.eval.EvalDebugAdapter;
import consulo.component.ProcessCanceledException;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.breakpoint.XLineBreakpoint;
import consulo.execution.debugger.dap.protocol.DAP;
import consulo.execution.debugger.dap.protocol.DAPFactory;
import consulo.execution.ui.ExecutionConsole;
import consulo.execution.ui.console.ConsoleView;
import consulo.logging.Logger;
import consulo.process.ProcessHandler;
import consulo.project.Project;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

/**
 * A debug session of the eval VM (the interpreter, or a build's macros): haxe
 * itself is the debug server, started with {@code -D eval-debugger=<port>};
 * the in-IDE {@link EvalDebugAdapter} translates its wire protocol to DAP over
 * a loopback socket pair, and the session's launch request completes once the
 * VM has connected and waits before main.
 */
public class InterpDebugProcess extends HaxeDapDebugProcess {
  private static final Logger LOG = Logger.getInstance(InterpDebugProcess.class);

  private final EvalDebugAdapter myAdapter;
  private final ProcessHandler myProcessHandler;
  private final List<String> mySourceDirectories;
  /** The adapter's id of each breakpoint, from its setBreakpoints answers. */
  private final Map<XLineBreakpoint<?>, Integer> myBreakpointIds = new ConcurrentHashMap<>();

  public InterpDebugProcess(XDebugSession session,
                            EvalDebugAdapter adapter,
                            ProcessHandler processHandler,
                            List<String> sourceDirectories) {
    super(session);
    myAdapter = adapter;
    myProcessHandler = processHandler;
    mySourceDirectories = List.copyOf(sourceDirectories);
  }


  @Override
  protected String getAdapterId() {
    return "haxe-eval";
  }

  // Consulo: upstream InterpDapBackend's capability flags. The exception
  // filters stay ON even with every exception breakpoint disabled: the VM's
  // default is to stop on every throw, the adapter maps the filter words onto
  // the VM's setExceptionOptions.
  @Override
  protected boolean supportsExceptionFilters() {
    return true;
  }

  // the adapter emulates custom/stepIntoFunction via sub-expression stepping
  @Override
  protected @Nullable XSmartStepIntoHandler<?> createSmartStepIntoHandler() {
    return new PsiResolvedSmartStepHandler(this);
  }

  @Override
  protected boolean supportsExpressionStepping() {
    return true;
  }


  /** The eval VM dies on a condition it cannot parse, so only one well-formed expression is let through. */
  @Override
  protected @Nullable String conditionProblem(String condition) {
    return InterpConditionValidator.problem(getSession().getProject(), condition);
  }

  @Override
  protected DAP createDAP(DAPFactory factory) {
    DAP dap;
    try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      Socket clientSide = new Socket(listener.getInetAddress(), listener.getLocalPort());
      myAdapter.start(new DapConnection(listener.accept()));
      dap = factory.createStreamDAP(clientSide.getInputStream(), clientSide.getOutputStream());
    }
    catch (IOException e) {
      String message = "The eval debug adapter could not start: " + e.getMessage();
      LOG.warn(message, e);
      getSession().reportError(message);
      getSession().stop();
      myProcessHandler.destroyProcess();
      throw new ProcessCanceledException(e);
    }
    Project project = getSession().getProject();
    return new HaxeSourceMappingDAP(dap, (source, frame) -> {
      String path = FileUtil.toSystemIndependentName(source.path);
      VirtualFile file = DapSourceResolver.findUnderRoots(path, mySourceDirectories);
      if (file == null) {
        file = DapSourceResolver.findByName(project, path, mySourceDirectories);
      }
      return file != null ? file.getPath() : null;
    });
  }

  @Override
  protected void updateBreakpointState(XLineBreakpoint<?> lineBreakpoint, Breakpoint breakpoint) {
    if (breakpoint.id != null) {
      myBreakpointIds.put(lineBreakpoint, breakpoint.id);
    }
    super.updateBreakpointState(lineBreakpoint, breakpoint);
  }

  /**
   * The eval VM reports a breakpoint stop without naming the breakpoint, and
   * without the id the session treats the stop as a plain suspension (no log
   * message, no "don't suspend"): the id is recovered from the top frame's
   * position before the stop is handled.
   */
  @Override
  protected void onStopped(StoppedEvent event) {
    boolean unnamedBreakpoint = "breakpoint".equals(event.reason)
                                && (event.hitBreakpointIds == null || event.hitBreakpointIds.length == 0);
    if (!unnamedBreakpoint) {
      super.onStopped(event);
      return;
    }
    StackTraceArguments arguments = new StackTraceArguments();
    arguments.threadId = event.threadId == null ? 0 : event.threadId;
    arguments.levels = 1;
    getDAP().stackTrace(arguments).whenComplete((trace, error) -> {
      Integer id = trace == null ? null : breakpointAt(trace);
      if (id != null) {
        event.hitBreakpointIds = new int[]{id};
      }
      super.onStopped(event);
    });
  }

  private @Nullable Integer breakpointAt(StackTraceResult trace) {
    if (trace.stackFrames == null || trace.stackFrames.length == 0) return null;
    StackFrame top = trace.stackFrames[0];
    if (top.source == null || top.source.path == null) return null;
    String path = FileUtil.toSystemIndependentName(top.source.path);
    int line = createContext().lineMapper().fromDAP(top.line);
    for (Map.Entry<XLineBreakpoint<?>, Integer> entry : myBreakpointIds.entrySet()) {
      XLineBreakpoint<?> breakpoint = entry.getKey();
      if (breakpoint.getLine() == line && path.equals(FileUtil.toSystemIndependentName(VirtualFileUtil.urlToPath(breakpoint.getFileUrl())))) {
        return entry.getValue();
      }
    }
    return null;
  }

  @Override
  protected @Nullable ProcessHandler doGetProcessHandler() {
    return myProcessHandler;
  }

  @Override
  public ExecutionConsole createConsole() {
    ExecutionConsole console = super.createConsole();
    if (console instanceof ConsoleView consoleView) {
      consoleView.attachToProcess(myProcessHandler);
    }
    return console;
  }

  @Override
  protected void stopImpl() {
    super.stopImpl();
    try {
      myAdapter.close();
    }
    catch (IOException ignored) {
    }
    if (!myProcessHandler.isProcessTerminated()) {
      myProcessHandler.destroyProcess();
    }
  }
}
