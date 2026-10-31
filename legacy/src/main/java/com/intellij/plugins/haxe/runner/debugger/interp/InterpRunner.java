package com.intellij.plugins.haxe.runner.debugger.interp;

import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunnerSettings;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.execution.runner.GenericProgramRunner;

/**
 * Plain Run for the Haxe interpreter configuration; keys on
 * {@link InterpRunConfiguration} only, so the legacy runners never see it.
 */
public class InterpRunner extends GenericProgramRunner<RunnerSettings> {
  public static final String RUNNER_ID = "HaxeInterpRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultRunExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof InterpRunConfiguration;
  }
}
