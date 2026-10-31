package com.intellij.plugins.haxe.v2.buildtools.projectmodel;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

/**
 * After a build file is registered (or marked as a tests build), offers to
 * derive folders from it when any of its classpath directories is not yet
 * covered by a source root: resolvable classpath directories become source
 * roots, output locations become excluded. A module whose MAIN sources are
 * configured still gets the offer for a tests build's separate tree —
 * breakpoint resolution needs it marked. Same derivation the silent
 * first-open pass uses ({@link HaxeSourceRootsInitializer}); here the user
 * decides. Call on the EDT.
 */
public final class HaxeSourceRootsOffer {

  private HaxeSourceRootsOffer() {
  }

  public static void offerFor(Project project, String containerId, VirtualFile file) {
    // TODO Consulo: HaxeSourceRootsInitializer.uncoveredSourceDirs and HaxeSourceRootsApplier.applyFromBuildFileAsync
    //  are Kotlin sources on the IntelliJ workspace model, not ported; the offer is not shown until they are.
    //  Upstream: detect the build file type, compute the uncovered classpath directories, ask
    //  (MessageDialogBuilder.yesNo(...).icon(Messages.getQuestionIcon()).project(project).isYes()) and apply.
  }
}
