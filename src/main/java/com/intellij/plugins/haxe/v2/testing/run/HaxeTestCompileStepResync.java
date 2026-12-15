package com.intellij.plugins.haxe.v2.testing.run;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import jakarta.inject.Inject;

/**
 * Recomputes test configurations' persisted before-run compile steps when a
 * library sync finished (build files reparsed) or a build setting
 * changes (the tool window's target selection): the tests build's content
 * and its selected target feed those arguments (the suite-name define,
 * single-stage vs artifact), so an hxml edit or a target switch must reach
 * existing configurations without waiting for them to be re-edited.
 * <p>
 * Consulo: one topic per listener class - the settings half is
 * {@link HaxeTestCompileStepSettingsResync}.
 */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeTestCompileStepResync implements HaxeBuildEventListener {

  private final Project project;

  @Inject
  public HaxeTestCompileStepResync(Project project) {
    this.project = project;
  }

  @Override
  public void librariesSynced() {
    resync(project);
  }

  static void resync(Project project) {
    // resyncCompileSteps schedules its own background compute + EDT apply
    if (!project.isDisposed()) {
      HaxeTestRunConfigurations.resyncCompileSteps(project);
    }
  }
}
