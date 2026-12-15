package com.intellij.plugins.haxe.profiler.bridge;

import consulo.annotation.component.ExtensionImpl;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.profiler.configuration.ProfilerConfigurationState;
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.ui.RunContentDescriptor;
import consulo.process.ExecutionException;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * Runs a Haxe profilable configuration under the "Run with Profiler"
 * executor when the chosen profiler configuration matches its lane. The
 * profiled behaviour itself lives with each lane's configuration, which asks
 * {@code HaxeProfilerExecutorSupport} for its additions (for example,
 * HashLink's getState injects {@code --profile}, an hxcpp run gets its
 * bootstrap through the before-launch compile).
 */
// Consulo: the platform's default runner shows the run content; the configuration's state
// already is the profiling one
@ExtensionImpl
public class HaxeProfilerRunner extends DefaultProgramRunner {

  public static final String RUNNER_ID = "HaxeHlProfilerRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    if (!(profile instanceof HaxeProfilableRunConfiguration configuration) || !configuration.isProfilingReady()) {
      return false;
    }
    ProfilerConfigurationState state = HaxeProfilerConfigurations.stateForExecutor(executorId);
    return state != null
           && HaxeProfilerConfigurations.typeIdsFor(configuration.profilingLane()).contains(state.getConfigurationTypeId());
  }

  @Override
  protected @Nullable RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    // the state is already the profiling one - the configuration's getState
    // saw the profiler executor through HaxeProfilerExecutorSupport
    return super.doExecute(state, environment);
  }
}
