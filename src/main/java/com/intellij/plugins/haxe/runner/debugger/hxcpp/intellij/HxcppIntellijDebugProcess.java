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
package com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij;

import com.intellij.plugins.haxe.runner.debugger.dap.ide.PsiResolvedSmartStepHandler;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.HaxeDapDebugProcess;
import consulo.execution.debug.step.XSmartStepIntoHandler;
import com.intellij.plugins.haxe.runner.debugger.dap.HaxeSourceMappingDAP;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapSourceResolver;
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
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A debug session with the IntelliJ HXCPP debug server compiled into the
 * program: the runner listens on a loopback port and starts the program with
 * that address in its environment, the program's embedded server connects
 * out during startup and holds the program before {@code main} until
 * {@code configurationDone}. The accepted connection is the launch, so there
 * is no launch request.
 */
public class HxcppIntellijDebugProcess extends HaxeDapDebugProcess {
  private static final Logger LOG = Logger.getInstance(HxcppIntellijDebugProcess.class);

  /** Env vars read by the haxelib's Config.resolve (env beats defines beats defaults). */
  public static final String ENV_DEBUG_HOST = "HXCPP_DEBUG_HOST";
  public static final String ENV_DEBUG_PORT = "HXCPP_DEBUG_PORT";
  /** Generous: the debuggee connects during process startup, typically instantly. */
  private static final int CONNECT_TIMEOUT_MILLIS = 30_000;
  private static final String DEBUG_SERVER_LIB = "intellij-hxcpp-debug-server";

  private final ServerSocket myListener;
  private final ProcessHandler myProcessHandler;
  private final List<String> mySourceDirectories;

  public HxcppIntellijDebugProcess(XDebugSession session,
                                   ServerSocket listener,
                                   ProcessHandler processHandler,
                                   List<String> sourceDirectories) {
    super(session);
    myListener = listener;
    myProcessHandler = processHandler;
    mySourceDirectories = List.copyOf(sourceDirectories);
  }


  @Override
  protected String getAdapterId() {
    return "hxcpp";
  }

  // Consulo: upstream HxcppIntellijBackend's capability flags
  @Override
  protected boolean supportsExceptionFilters() {
    return true; // uncaught/critical (see the server's initialize capabilities)
  }

  @Override
  protected @Nullable XSmartStepIntoHandler<?> createSmartStepIntoHandler() {
    return new PsiResolvedSmartStepHandler(this); // the server implements custom/stepIntoFunction
  }

  @Override
  protected boolean supportsToStringRendering() {
    return true; // the server implements custom/setToStringRendering
  }


  @Override
  protected DAP createDAP(DAPFactory factory) {
    Socket debuggee;
    try {
      myListener.setSoTimeout(CONNECT_TIMEOUT_MILLIS);
      debuggee = myListener.accept();
      myListener.close();
    }
    catch (SocketTimeoutException e) {
      throw failStart("The program did not connect to the debugger within " + CONNECT_TIMEOUT_MILLIS / 1000
                      + "s - was it compiled with -debug and -lib " + DEBUG_SERVER_LIB + "?", e);
    }
    catch (IOException e) {
      throw failStart("The debugger could not accept the program's connection: " + e.getMessage(), e);
    }

    DAP dap;
    try {
      dap = factory.createStreamDAP(debuggee.getInputStream(), debuggee.getOutputStream());
    }
    catch (IOException e) {
      throw failStart("The debugger could not read the program's connection: " + e.getMessage(), e);
    }
    Project project = getSession().getProject();
    return new HaxeSourceMappingDAP(dap, (source, frame) -> {
      VirtualFile file = DapSourceResolver.findUnderRoots(FileUtil.toSystemIndependentName(source.path), mySourceDirectories);
      if (file == null) {
        file = DapSourceResolver.findByName(project, FileUtil.toSystemIndependentName(source.path), mySourceDirectories);
      }
      return file != null ? file.getPath() : null;
    });
  }

  private ProcessCanceledException failStart(String message, Exception cause) {
    LOG.warn(message, cause);
    getSession().reportError(message);
    getSession().stop();
    myProcessHandler.destroyProcess();
    return new ProcessCanceledException(cause);
  }

  @Override
  protected CompletableFuture<?> startDebuggee(DAP dap) {
    // the accepted connection is the launch
    return CompletableFuture.completedFuture(null);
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
      myListener.close();
    }
    catch (IOException ignored) {
    }
    // the server does not end the program on disconnect
    if (!myProcessHandler.isProcessTerminated()) {
      myProcessHandler.destroyProcess();
    }
  }
}
