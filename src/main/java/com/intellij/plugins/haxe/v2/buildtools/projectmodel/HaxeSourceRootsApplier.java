package com.intellij.plugins.haxe.v2.buildtools.projectmodel;

import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.project.Project;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.List;

/**
 * Applies one build file's source/excluded roots to its module on demand —
 * the user-consented counterpart of {@link HaxeSourceRootsInitializer}'s silent
 * first-open pass, used by the add-build-file actions after the user accepts
 * the offer.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeSourceRootsApplier {
  private final Project myProject;

  @Inject
  public HaxeSourceRootsApplier(Project project) {
    myProject = project;
  }

  public static HaxeSourceRootsApplier getInstance(Project project) {
    return project.getInstance(HaxeSourceRootsApplier.class);
  }

  public void applyFromBuildFileAsync(String moduleName, HaxeBuildFile buildFile) {
    // Consulo: a smart-mode non-blocking read action instead of smartReadAction in the service's coroutine scope
    ReadAction.nonBlocking(() -> HaxeSourceRootsInitializer.planFor(myProject, moduleName, List.of(buildFile)))
      .inSmartMode(myProject)
      .expireWhen(myProject::isDisposed)
      .finishOnUiThread(Application::getDefaultModalityState, plan -> {
        if (plan != null) {
          HaxeSourceRootsInitializer.applyPlans(myProject, List.of(plan));
        }
      })
      .submitDefault();
  }
}
