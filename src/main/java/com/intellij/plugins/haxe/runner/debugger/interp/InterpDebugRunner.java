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

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import com.intellij.plugins.haxe.runner.debugger.eval.EvalDebugAdapter;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.FileDocumentManager;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.debug.XDebugProcess;
import consulo.execution.debug.XDebugProcessStarter;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.ui.RunContentDescriptor;
import consulo.module.Module;
import consulo.module.content.ModuleRootManager;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Debug for {@link InterpRunConfiguration}: haxe runs with {@code -debug} and
 * the define that makes its eval VM connect to the session's
 * {@link EvalDebugAdapter} before running main (or before the macros run, for
 * a regular build).
 */
@ExtensionImpl
public class InterpDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "InterpDebugRunner";
  /** Generous: the eval VM connects during compiler startup, typically instantly. */
  private static final long VM_CONNECT_TIMEOUT_MILLIS = 30_000;

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof InterpRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    InterpRunConfiguration configuration = (InterpRunConfiguration)env.getRunProfile();
    HaxeProjectTrust.requireTrustForRun(project);
    Module module = configuration.requireModule();

    FileDocumentManager.getInstance().saveAllDocuments();

    EvalDebugAdapter adapter;
    try {
      adapter = new EvalDebugAdapter(VM_CONNECT_TIMEOUT_MILLIS);
    }
    catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("interp.runner.listener.failed", e.getMessage()));
    }

    ProcessHandler processHandler;
    try {
      // -debug, which every lane's debug build compiles with, and the define that makes the VM connect
      List<String> debugArguments = List.of("-debug", "-D", "eval-debugger=127.0.0.1:" + adapter.getVmPort());
      processHandler = DapExecutableRunConfigurationBase.startProcessHandler(configuration.createCommandLine(debugArguments));
    }
    catch (ExecutionException e) {
      closeQuietly(adapter);
      throw e;
    }
    ProcessTerminatedListener.attach(processHandler, project);

    List<String> sourceDirectories = sourceDirectories(configuration, module);
    XDebugSession session = XDebuggerManager.getInstance(project).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) {
        InterpDebugProcess process = new InterpDebugProcess(session, adapter, processHandler, sourceDirectories);
        process.start();
        return process;
      }
    });
    return session.getRunContentDescriptor();
  }

  private static void closeQuietly(EvalDebugAdapter adapter) {
    try {
      adapter.close();
    }
    catch (IOException ignored) {
    }
  }

  // Consulo: the interpreter has no build step; its working directory and the module's source roots scope the sources
  private static List<String> sourceDirectories(InterpRunConfiguration configuration, Module module) {
    List<String> directories = new ArrayList<>();
    Path workDirectory = configuration.resolveWorkingDirectory();
    if (workDirectory != null) {
      directories.add(workDirectory.toString().replace('\\', '/'));
    }
    for (VirtualFile root : ModuleRootManager.getInstance(module).getSourceRoots()) {
      directories.add(root.getPath());
    }
    return directories;
  }
}
