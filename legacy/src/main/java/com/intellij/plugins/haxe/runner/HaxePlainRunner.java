package com.intellij.plugins.haxe.runner;

import consulo.process.ExecutionException;
import consulo.execution.ExecutionResult;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RunnerSettings;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.GenericProgramRunner;
import com.intellij.execution.ui.ExecutionUiService;
import consulo.execution.ui.RunContentDescriptor;

/**
 * Plain Run for one run configuration class: the Run executor only, executing
 * the configuration's own state and showing it in the Run tool window. Keying
 * on a single class keeps every other runner out of that configuration's
 * launches and this one out of theirs.
 */
public abstract class HaxePlainRunner extends GenericProgramRunner<RunnerSettings> {

  private final String runnerId;
  private final Class<? extends RunProfile> profileClass;

  protected HaxePlainRunner(String runnerId, Class<? extends RunProfile> profileClass) {
    this.runnerId = runnerId;
    this.profileClass = profileClass;
  }

  @Override
  public String getRunnerId() {
    return runnerId;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultRunExecutor.EXECUTOR_ID.equals(executorId) && profileClass.isInstance(profile);
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    ExecutionResult result = state.execute(environment.getExecutor(), this);
    return ExecutionUiService.getInstance().showRunContent(result, environment);
  }
}
