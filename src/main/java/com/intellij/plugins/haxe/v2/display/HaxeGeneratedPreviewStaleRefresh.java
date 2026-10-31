package com.intellij.plugins.haxe.v2.display;

import consulo.fileEditor.FileEditorManager;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import consulo.fileEditor.EditorNotifications;
import consulo.util.collection.ContainerUtil;

import java.util.List;
import consulo.annotation.component.TopicImpl;
import consulo.annotation.component.ComponentScope;

/**
 * Re-queries the stale banner of every open generated-code preview when a
 * Haxe source changes on disk. The banner is collected later, after
 * {@link HaxeSavedSourcesStamp} has counted the same change.
 */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeGeneratedPreviewStaleRefresh implements BulkFileListener {
  private final Project project;

  public HaxeGeneratedPreviewStaleRefresh(Project project) {
    this.project = project;
  }

  @Override
  public void after(List<? extends VFileEvent> events) {
    if (!ContainerUtil.exists(events, HaxeSavedSourcesStamp::isHaxeSourceChange)) return;
    EditorNotifications notifications = EditorNotifications.getInstance(project);
    for (VirtualFile file : FileEditorManager.getInstance(project).getOpenFiles()) {
      if (HaxeGeneratedCodePreview.isPreview(file)) {
        notifications.updateNotifications(file);
      }
    }
  }
}
