package com.intellij.plugins.haxe.v2.editor;

import jakarta.inject.Inject;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import consulo.fileEditor.EditorNotifications;
import consulo.annotation.component.TopicImpl;
import consulo.annotation.component.ComponentScope;

/** Re-queries the editor banners when a build-tool failure appears, changes or clears. */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeBuildToolFailureBannerRefresh implements HaxeBuildEventListener {
  private final Project project;

  @Inject

  public HaxeBuildToolFailureBannerRefresh(Project project) {
    this.project = project;
  }

  @Override
  public void failureRecorded(String key) {
    EditorNotifications.getInstance(project).updateAllNotifications();
  }
}
