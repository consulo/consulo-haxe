package com.intellij.plugins.haxe.v2;

import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildFileChangeListener;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildFileMoveTracker;
import com.intellij.plugins.haxe.v2.display.HaxeGeneratedPreviewStaleRefresh;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import jakarta.inject.Inject;

import java.util.List;

/**
 * Consulo: VFS events are an application-level topic, upstream's listeners are
 * per project - this runs them for every open project.
 */
@TopicImpl(ComponentScope.APPLICATION)
public final class HaxeProjectBulkFileListener implements BulkFileListener {
  private final ProjectManager myProjectManager;

  @Inject
  public HaxeProjectBulkFileListener(ProjectManager projectManager) {
    myProjectManager = projectManager;
  }

  @Override
  public void after(List<? extends VFileEvent> events) {
    for (Project project : myProjectManager.getOpenProjects()) {
      if (project.isDisposed()) continue;
      new HaxeBuildFileChangeListener(project).after(events);
      new HaxeBuildFileMoveTracker(project).after(events);
      new HaxeGeneratedPreviewStaleRefresh(project).after(events);
    }
  }
}
