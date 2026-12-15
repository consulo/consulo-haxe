package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.Project;
import com.intellij.plugins.haxe.haxelib.HaxelibCacheManager;
import com.intellij.plugins.haxe.haxelib.HaxelibUtil;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeLimeProjectInfoService;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeNmeProjectInfoService;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeInstalledLibraries;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerCaches;

/**
 * The one list of what the build tools cache, with the three ways of
 * dropping it: one build file's tool evaluations (Reload on its row),
 * everything derived from the build files and the compiler (Sync), and that
 * plus haxelib's metadata and installed picture (Purge). A new cache is
 * added here, not to each command.
 */
public final class HaxeBuildCaches {
  private HaxeBuildCaches() {
  }

  /** Drops one build file's lime/nme evaluations (every target and toolchain); the next ask re-runs the tool. */
  public static void clearEvaluations(Project project, String buildFilePath) {
    HaxeLimeProjectInfoService.getInstance(project).invalidate(buildFilePath);
    HaxeNmeProjectInfoService.getInstance(project).invalidate(buildFilePath);
  }

  /**
   * Drops every tool evaluation and every compiler-derived cache, restarts
   * highlighting and announces {@link HaxeBuildEventListener#derivedCachesCleared}.
   * A context compiled from the old configuration would keep answering
   * otherwise. Call on the EDT.
   */
  public static void clearDerivedCaches(Project project, String reason) {
    HaxeLimeProjectInfoService.getInstance(project).clearCache();
    HaxeNmeProjectInfoService.getInstance(project).clearCache();
    HaxeCompilerCaches.clearAndRehighlight(project, reason);
    HaxeBuildEventListener.Events.publisher(project).derivedCachesCleared();
  }

  /** {@link #clearDerivedCaches} plus haxelib's metadata caches and its installed picture. Call on the EDT. */
  public static void purge(Project project) {
    HaxelibUtil.clearCache();
    HaxelibCacheManager.getAllInstances().forEach(HaxelibCacheManager::reload);
    HaxeInstalledLibraries.getInstance(project).refreshAsync();
    clearDerivedCaches(project, "haxe: caches purged");
  }
}
