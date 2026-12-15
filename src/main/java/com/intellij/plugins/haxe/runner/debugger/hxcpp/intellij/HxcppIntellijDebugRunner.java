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

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import com.intellij.plugins.haxe.v2.runconfig.HaxeActionBeforeRunTaskProvider;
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
import consulo.process.cmd.GeneralCommandLine;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;

/**
 * Debug runner for the HXCPP (IntelliJ debug server) configuration. Binds an
 * ephemeral loopback listener BEFORE spawning the debuggee with that
 * listener's address in the HXCPP_DEBUG_HOST/PORT env vars — the
 * executable's embedded debug server connects out during startup and holds
 * the program before {@code main} until the IDE finishes configuring. An
 * ephemeral port per session means no port setting, no collisions between
 * concurrent sessions, and no leftover-instance poisoning.
 */
@ExtensionImpl
public class HxcppIntellijDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "HxcppIntellijDebugRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof HxcppIntellijRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    HxcppIntellijRunConfiguration configuration = (HxcppIntellijRunConfiguration)env.getRunProfile();
    Module module = configuration.requireModule();
    List<String> sourceDirectories = sourceDirectories(configuration, module);

    FileDocumentManager.getInstance().saveAllDocuments();

    ServerSocket listener;
    try {
      listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
    }
    catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("hxcpp.intellij.runner.listen.failed", e.getMessage()));
    }

    ProcessHandler processHandler;
    try {
      GeneralCommandLine commandLine = configuration.createCommandLine()
        .withEnvironment(HxcppIntellijDebugProcess.ENV_DEBUG_HOST, listener.getInetAddress().getHostAddress())
        .withEnvironment(HxcppIntellijDebugProcess.ENV_DEBUG_PORT, Integer.toString(listener.getLocalPort()));
      processHandler = DapExecutableRunConfigurationBase.startProcessHandler(commandLine);
    }
    catch (ExecutionException e) {
      closeQuietly(listener);
      throw e;
    }
    ProcessTerminatedListener.attach(processHandler, project);

    XDebugSession session = XDebuggerManager.getInstance(project).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) {
        HxcppIntellijDebugProcess process = new HxcppIntellijDebugProcess(session, listener, processHandler, sourceDirectories);
        process.start();
        return process;
      }
    });
    return session.getRunContentDescriptor();
  }

  private static void closeQuietly(ServerSocket listener) {
    try {
      listener.close();
    }
    catch (IOException ignored) {
    }
  }

  /** The build step's classpaths; without a build step the module's source roots stand in for them. */
  private static List<String> sourceDirectories(HxcppIntellijRunConfiguration configuration, Module module) {
    List<String> buildStepDirectories = HaxeActionBeforeRunTaskProvider.buildStepSourceDirectories(configuration);
    if (!buildStepDirectories.isEmpty()) return buildStepDirectories;
    List<String> directories = new ArrayList<>();
    for (VirtualFile root : ModuleRootManager.getInstance(module).getSourceRoots()) {
      directories.add(root.getPath());
    }
    return directories;
  }
}
