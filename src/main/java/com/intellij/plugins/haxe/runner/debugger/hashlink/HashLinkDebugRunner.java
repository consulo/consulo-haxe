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
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.ui.RunContentDescriptor;
import consulo.module.Module;
import consulo.module.content.ModuleRootManager;
import consulo.process.ExecutionException;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Debug for {@link HashLinkRunConfiguration}: a DAP session with the bundled
 * HashLink debug adapter, see {@link HashLinkDebugProcess}.
 */
@ExtensionImpl
public class HashLinkDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "HashLinkDebugRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof HashLinkRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    HashLinkRunConfiguration configuration = (HashLinkRunConfiguration)env.getRunProfile();
    Module module = configuration.requireModule();
    Path hlExecutable = configuration.resolveHlExecutable(module);
    Path program = configuration.resolveProgram(module);
    Path workingDirectory = configuration.effectiveWorkingDirectory(module);
    Path adapter = HashLinkAdapterFile.get();
    List<String> sourceDirectories = sourceDirectories(configuration, module);

    FileDocumentManager.getInstance().saveAllDocuments();

    XDebugSession session = XDebuggerManager.getInstance(project).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) {
        HashLinkDebugProcess process =
          new HashLinkDebugProcess(session, hlExecutable, adapter, program, workingDirectory, sourceDirectories);
        process.start();
        return process;
      }
    });
    return session.getRunContentDescriptor();
  }

  /** The build step's classpaths; without a build step the module's source roots stand in for them. */
  private static List<String> sourceDirectories(HashLinkRunConfiguration configuration, Module module) {
    List<String> buildStepDirectories = HaxeActionBeforeRunTaskProvider.buildStepSourceDirectories(configuration);
    if (!buildStepDirectories.isEmpty()) return buildStepDirectories;
    List<String> directories = new ArrayList<>();
    for (VirtualFile root : ModuleRootManager.getInstance(module).getSourceRoots()) {
      directories.add(root.getPath());
    }
    return directories;
  }
}
