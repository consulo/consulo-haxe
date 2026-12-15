package com.intellij.plugins.haxe.model;

import consulo.project.Project;
import consulo.language.psi.PsiModificationTrackerListener;
import consulo.annotation.component.TopicImpl;
import consulo.annotation.component.ComponentScope;
import jakarta.inject.Inject;

/** Every PSI change drops the plugin's resolution caches ({@link HaxeResolveCaches#clear}). */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeResolveCachePsiChangeListener implements PsiModificationTrackerListener {

  private final Project project;

  @Inject
  public HaxeResolveCachePsiChangeListener(Project project) {
    this.project = project;
  }

  @Override
  public void modificationCountChanged() {
    HaxeResolveCaches.clear(project);
  }
}
