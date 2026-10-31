package com.intellij.plugins.haxe.model;

import consulo.project.Project;
import consulo.language.psi.PsiModificationTracker;

/** Every PSI change drops the plugin's resolution caches ({@link HaxeResolveCaches#clear}). */
public final class HaxeResolveCachePsiChangeListener implements PsiModificationTracker.Listener {

  private final Project project;

  public HaxeResolveCachePsiChangeListener(Project project) {
    this.project = project;
  }

  @Override
  public void modificationCountChanged() {
    HaxeResolveCaches.clear(project);
  }
}
