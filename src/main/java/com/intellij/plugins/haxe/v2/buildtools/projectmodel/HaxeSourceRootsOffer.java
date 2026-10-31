package com.intellij.plugins.haxe.v2.buildtools.projectmodel;

import consulo.application.ReadAction;
import consulo.project.Project;
import consulo.ide.impl.idea.openapi.ui.MessageDialogBuilder;
import consulo.ui.ex.awt.Messages;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileType;
import java.util.List;
import consulo.ui.ex.awt.MessageDialogBuilder;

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
    HaxeBuildFileType type = ReadAction.computeBlocking(() -> HaxeBuildFileScanner.detectType(project, file));
    if (type == null) return;
    HaxeBuildFile buildFile = new HaxeBuildFile(file, type);
    List<String> uncovered = ReadAction.computeBlocking(
      () -> HaxeSourceRootsInitializer.INSTANCE.uncoveredSourceDirs(project, containerId, buildFile));
    if (uncovered.isEmpty()) return;

    boolean accepted = MessageDialogBuilder
      .yesNo(HaxeBundle.message("haxe.roots.offer.title"), HaxeBundle.message("haxe.roots.offer.message", file.getName()))
      .icon(Messages.getQuestionIcon())
      .ask(project);
    if (!accepted) return;

    HaxeSourceRootsApplier.getInstance(project).applyFromBuildFileAsync(containerId, buildFile);
  }
}
