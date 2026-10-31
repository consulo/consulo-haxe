package com.intellij.plugins.haxe.v2.runconfig;

import consulo.execution.executor.Executor;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.ExecutionUtil;
import consulo.project.Project;

/** Launches a stored run configuration the way the main toolbar does. */
public final class HaxeConfigurationLaunches {

  private HaxeConfigurationLaunches() {
  }

  /** Selects the configuration in the dropdown and runs it under the executor. */
  public static void runSelected(Project project,
                                 RunnerAndConfigurationSettings settings,
                                 Executor executor) {
    RunManager.getInstance(project).setSelectedConfiguration(settings);
    // ExecutionUtil (not ProgramRunnerUtil) routes through restartRunProfile,
    // which enforces single-instance configurations with the stop-and-rerun dialog
    ExecutionUtil.runConfiguration(settings, executor);
  }
}
