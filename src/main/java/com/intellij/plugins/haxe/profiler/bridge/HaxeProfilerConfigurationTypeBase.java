package com.intellij.plugins.haxe.profiler.bridge;

import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.configuration.RunProfile;
import consulo.execution.profiler.configuration.ProfilerAttacher;
import consulo.execution.profiler.configuration.ProfilerConfigurationState;
import consulo.execution.profiler.configuration.ProfilerConfigurationTypeBase;
import consulo.execution.profiler.configuration.ProfilerStarter;
import consulo.execution.profiler.icon.ExecutionProfilerIconGroup;
import consulo.project.Project;
import consulo.ui.image.Image;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * The shape every Haxe entry of the Run-with-Profiler executor shares:
 * the platform's profiler icon, the Haxe settings group, a starter gated on
 * the run configuration's lane and readiness, and no attach-to-running
 * (every lane's collection starts with the process). Subclasses contribute
 * the id, the display name, their state and settings form.
 * <p>
 * Consulo: the platform persists states through XmlSerializer, so upstream's
 * readState/writeState element mapping is gone.
 */
public abstract class HaxeProfilerConfigurationTypeBase<S extends ProfilerConfigurationState>
  extends ProfilerConfigurationTypeBase<S> {

  /** The run-configuration lane this profiler entry serves. */
  public abstract HaxeProfilableRunConfiguration.Lane lane();

  @Override
  public final Image getIcon() {
    // the same icon the Run with Profiler button carries
    return ExecutionProfilerIconGroup.profile();
  }

  @Override
  public final String getLanguageSettingsGroup() {
    return HaxeProfilerConfigurableProvider.LANGUAGE_SETTINGS_GROUP;
  }

  @Override
  public final ProfilerStarter createStarter(S state) {
    HaxeProfilableRunConfiguration.Lane lane = lane();
    return new ProfilerStarter() {
      /** Drives the run widget's profiler BUTTON: enabled only while the SELECTED configuration is profilable. */
      @Override
      public boolean isApplicable(Project project) {
        RunnerAndConfigurationSettings selected = RunManager.getInstance(project).getSelectedConfiguration();
        return selected != null && canRun(selected.getConfiguration());
      }

      /**
       * The launch-time gate: the lane keeps this entry off other targets'
       * runs, and the readiness gate is false while indexing and when a
       * target switch left the configuration stale.
       */
      @Override
      public boolean canRun(RunProfile profile) {
        return profile instanceof HaxeProfilableRunConfiguration configuration
               && configuration.profilingLane() == lane
               && configuration.isProfilingReady();
      }
    };
  }

  /** Every lane's collection starts with the process: nothing attaches to a running one. */
  @Override
  public final @Nullable ProfilerAttacher createAttacher(S state) {
    return null;
  }
}
