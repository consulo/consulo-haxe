package com.intellij.plugins.haxe.v2.testing.run;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildSettingsListener;
import jakarta.inject.Inject;

/**
 * The build-settings half of {@link HaxeTestCompileStepResync}: a target
 * switch or any other build setting recomputes the test configurations'
 * compile steps.
 */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeTestCompileStepSettingsResync implements HaxeBuildSettingsListener {

  private final Project project;

  @Inject
  public HaxeTestCompileStepSettingsResync(Project project) {
    this.project = project;
  }

  @Override
  public void anySettingChanged() {
    HaxeTestCompileStepResync.resync(project);
  }
}
