package com.intellij.plugins.haxe.v2.editor;

import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import consulo.fileEditor.EditorNotifications;

/** Re-queries the editor banners when a build-tool failure appears, changes or clears. */
public final class HaxeBuildToolFailureBannerRefresh implements HaxeBuildEventListener {
  private final Project project;

  public HaxeBuildToolFailureBannerRefresh(Project project) {
    this.project = project;
  }

  @Override
  public void failureRecorded(String key) {
    EditorNotifications.getInstance(project).updateAllNotifications();
  }
}
