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
package com.intellij.plugins.haxe.runner.debugger.hashlink;

import com.intellij.plugins.haxe.runner.debugger.dap.ide.AdapterTargetsSmartStepHandler;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.HaxeDapDebugProcess;
import consulo.execution.debug.step.XSmartStepIntoHandler;
import com.intellij.plugins.haxe.runner.debugger.dap.HaxeSourceMappingDAP;
import consulo.component.ProcessCanceledException;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XSourcePosition;
import consulo.execution.debug.icon.ExecutionDebugIconGroup;
import consulo.execution.debug.ui.XDebugTabLayouter;
import consulo.execution.debugger.dap.protocol.Scope;
import consulo.execution.debugger.dap.protocol.ScopesArguments;
import consulo.execution.debugger.dap.protocol.Variable;
import consulo.execution.debugger.dap.protocol.VariablesArguments;
import consulo.execution.ui.layout.PlaceInGrid;
import consulo.execution.ui.layout.RunnerLayoutUi;
import consulo.ui.ex.content.Content;
import consulo.execution.debugger.dap.protocol.DAP;
import consulo.execution.debugger.dap.protocol.DAPFactory;
import consulo.execution.debugger.dap.protocol.LaunchRequestArguments;
import consulo.execution.ui.console.ConsoleViewContentType;
import consulo.logging.Logger;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.process.ProcessHandlerBuilderFactory;
import consulo.process.ProcessOutputTypes;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * A HashLink debug session: the bundled DAP adapter ({@code hl hl-debug-adapter.hl})
 * announces its port on stdout, the session connects to it, and the adapter's
 * {@code launch} starts the program under {@code hl --debug} and attaches to it.
 * <p>
 * Consulo: upstream spawns the debuggee itself and has the adapter attach to
 * it; here the adapter launches the program, whose output arrives as DAP
 * {@code output} events.
 */
public class HashLinkDebugProcess extends HaxeDapDebugProcess {
  private static final Logger LOG = Logger.getInstance(HashLinkDebugProcess.class);

  private static final String LOCALHOST = "127.0.0.1";
  private static final String LISTENING_PREFIX = "DAP-ADAPTER-LISTENING:";
  private static final long ANNOUNCE_TIMEOUT_SECONDS = 15;
  private static final long ADAPTER_EXIT_TIMEOUT_MS = 2000;

  private final Path myHlExecutable;
  private final Path myAdapter;
  private final Path myProgram;
  private final Path myWorkingDirectory;
  private final List<String> mySourceDirectories;

  private volatile @Nullable ProcessHandler myAdapterHandler;

  public HashLinkDebugProcess(XDebugSession session,
                              Path hlExecutable,
                              Path adapter,
                              Path program,
                              Path workingDirectory,
                              List<String> sourceDirectories) {
    super(session);
    myHlExecutable = hlExecutable;
    myAdapter = adapter;
    myProgram = program;
    myWorkingDirectory = workingDirectory;
    mySourceDirectories = List.copyOf(sourceDirectories);
  }


  @Override
  protected String getAdapterId() {
    return "hashlink";
  }

  // Consulo: upstream HashLinkBackend's capability flags
  @Override
  protected boolean supportsExceptionFilters() {
    return true;
  }

  @Override
  protected String anyThrowFilterId() {
    return "all";
  }

  @Override
  protected String criticalFilterId() {
    return "vm"; // VM-raised errors: null access, out-of-bounds, cast, ...
  }

  @Override
  protected @Nullable XSmartStepIntoHandler<?> createSmartStepIntoHandler() {
    return new AdapterTargetsSmartStepHandler(this);
  }


  @Override
  protected DAP createDAP(DAPFactory factory) {
    CompletableFuture<Integer> announcedPort = new CompletableFuture<>();
    ProcessHandler handler = startAdapter(announcedPort);
    int port;
    try {
      port = announcedPort.get(ANNOUNCE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }
    catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      handler.destroyProcess();
      throw new ProcessCanceledException(e);
    }
    catch (Exception e) {
      handler.destroyProcess();
      throw failStart("The HashLink debug adapter did not announce its port", e);
    }
    Project project = getSession().getProject();
    return new HaxeSourceMappingDAP(factory.createSocketDAP(LOCALHOST, port), (source, frame) -> {
      VirtualFile file = HashLinkSourceResolver.resolve(project, source.path, frame.name, mySourceDirectories);
      return file != null ? file.getPath() : null;
    }, requestHooks());
  }

  /** Qualifies bare class names against the frame's file: the adapter resolves class-qualified statics only by full name. */
  @Override
  protected String qualifyExpression(@Nullable XSourcePosition position, String expression) {
    return HashLinkExpressionQualifier.qualify(getSession().getProject(), position, expression);
  }

  /** The "Registers" tab: the adapter's Registers scope of the selected frame. */
  @Override
  public XDebugTabLayouter createTabLayouter() {
    return new XDebugTabLayouter() {
      @Override
      public void registerAdditionalContent(RunnerLayoutUi ui) {
        HashLinkRegistersPanel panel = new HashLinkRegistersPanel(HashLinkDebugProcess.this);
        getSession().addSessionListener(panel);

        Content content = ui.createContent("HashLinkRegisters", panel, "Registers", ExecutionDebugIconGroup.nodeValue(), null);
        content.setCloseable(false);
        ui.addContent(content, 0, PlaceInGrid.center, false);
      }
    };
  }

  /** The variables of the frame's {@code registers} scope; empty without one. */
  CompletableFuture<List<Variable>> requestRegisters(int frameId) {
    DAP dap = getDAP();
    return dap.scopes(new ScopesArguments(frameId)).thenCompose(scopes -> {
      Scope registers = null;
      if (scopes != null && scopes.scopes != null) {
        for (Scope scope : scopes.scopes) {
          if ("registers".equals(scope.presentationHint)) {
            registers = scope;
          }
        }
      }
      if (registers == null) {
        return CompletableFuture.completedFuture(List.of());
      }
      return dap.variables(new VariablesArguments(registers.variablesReference))
        .thenApply(result -> result == null || result.variables == null ? List.<Variable>of() : List.of(result.variables));
    });
  }

  private ProcessHandler startAdapter(CompletableFuture<Integer> announcedPort) {
    GeneralCommandLine commandLine = new GeneralCommandLine(myHlExecutable.toString(), myAdapter.toString(), "--port", "0")
      .withCharset(StandardCharsets.UTF_8);
    ProcessHandler handler;
    try {
      handler = getSession().getProject().getApplication().getInstance(ProcessHandlerBuilderFactory.class)
        .newBuilder(commandLine)
        .build();
    }
    catch (ExecutionException e) {
      throw failStart("Failed to start the HashLink debug adapter: " + e.getMessage(), e);
    }
    myAdapterHandler = handler;
    handler.addProcessListener(new ProcessListener() {
      private final StringBuilder myPending = new StringBuilder();

      @Override
      public void onTextAvailable(ProcessEvent event, Key outputType) {
        if (outputType == ProcessOutputTypes.SYSTEM) return;
        if (!announcedPort.isDone() && outputType == ProcessOutputTypes.STDOUT) {
          myPending.append(event.getText());
          int lineEnd;
          while (!announcedPort.isDone() && (lineEnd = myPending.indexOf("\n")) >= 0) {
            String line = myPending.substring(0, lineEnd).trim();
            myPending.delete(0, lineEnd + 1);
            if (line.startsWith(LISTENING_PREFIX)) {
              announcedPort.complete(Integer.parseInt(line.substring(LISTENING_PREFIX.length()).trim()));
            }
          }
          return;
        }
        // the program's output arrives as DAP output events; what the adapter prints is its own
        getSession().getConsoleView().print(event.getText(), ConsoleViewContentType.SYSTEM_OUTPUT);
      }

      @Override
      public void processTerminated(ProcessEvent event) {
        announcedPort.completeExceptionally(new IllegalStateException("the adapter exited with code " + event.getExitCode()));
      }
    });
    handler.startNotify();
    return handler;
  }

  private ProcessCanceledException failStart(String message, Exception cause) {
    LOG.warn(message, cause);
    getSession().reportError(message);
    getSession().stop();
    return new ProcessCanceledException(cause);
  }

  @Override
  protected LaunchRequestArguments createLaunchRequestArguments() {
    HashLinkLaunchArguments arguments = new HashLinkLaunchArguments();
    arguments.program = myProgram.toString();
    arguments.cwd = myWorkingDirectory.toString();
    arguments.args = new String[0];
    arguments.hlPath = myHlExecutable.toString();
    return arguments;
  }

  @Override
  protected void stopImpl() {
    super.stopImpl();
    ProcessHandler handler = myAdapterHandler;
    if (handler != null && !handler.waitFor(ADAPTER_EXIT_TIMEOUT_MS)) {
      handler.destroyProcess();
    }
  }

  /** The adapter's launch arguments: the platform set plus the HashLink VM to run the program with. */
  public static class HashLinkLaunchArguments extends LaunchRequestArguments {
    public String hlPath;
  }
}
