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
package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import com.intellij.plugins.haxe.runner.debugger.dap.HaxeSourceMappingDAP;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapSourceResolver;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.HaxeDapDebugProcess;
import com.intellij.plugins.haxe.runner.debugger.dap.transport.DapConnection;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe.adapter.HxcppDebugAdapter;
import consulo.component.ProcessCanceledException;
import consulo.execution.debug.XDebugSession;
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
 * A debug session with the vshaxe hxcpp-debug-server compiled into the
 * program, through the in-process {@link HxcppDebugAdapter} translating DAP
 * to the server's wire protocol. The adapter binds its debuggee listener in
 * its constructor — before the runner spawns the debuggee — and the DAP
 * conversation runs over a loopback socket pair, so the IDE side is exactly
 * a DAP client; the launch request completes once the debuggee's server
 * connected to the adapter.
 * <p>
 * Consulo: replaces upstream's HxcppVshaxeBackend over its own DAP client.
 * The vshaxe protocol has no exception filters, no smart step into and no
 * toString control, so none of those features are enabled.
 */
public class HxcppVshaxeDebugProcess extends HaxeDapDebugProcess {
  private static final Logger LOG = Logger.getInstance(HxcppVshaxeDebugProcess.class);

  private final HxcppDebugAdapter myAdapter;
  private final ProcessHandler myProcessHandler;
  private final List<String> mySourceDirectories;

  public HxcppVshaxeDebugProcess(XDebugSession session,
                                 HxcppDebugAdapter adapter,
                                 ProcessHandler processHandler,
                                 List<String> sourceDirectories) {
    super(session);
    myAdapter = adapter;
    myProcessHandler = processHandler;
    mySourceDirectories = List.copyOf(sourceDirectories);
  }

  @Override
  protected String getAdapterId() {
    return "hxcpp-vshaxe";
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
      String message = "The hxcpp debug adapter could not start: " + e.getMessage();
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
    // a leftover instance blocks the compiled-in debug port for the next session
    if (!myProcessHandler.isProcessTerminated()) {
      myProcessHandler.destroyProcess();
    }
  }
}
