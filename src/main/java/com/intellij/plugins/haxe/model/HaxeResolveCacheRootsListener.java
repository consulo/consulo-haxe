package com.intellij.plugins.haxe.model;

import jakarta.inject.Inject;
import consulo.project.Project;
import consulo.module.content.layer.event.ModuleRootEvent;
import consulo.module.content.layer.event.ModuleRootListener;
import consulo.annotation.component.TopicImpl;
import consulo.annotation.component.ComponentScope;

/**
 * A module's roots or libraries changed (the library sync drops and adds
 * haxelib libraries this way): the plugin's own caches must not answer
 * from the old set. The platform drops its resolve caches and restarts
 * highlighting on a roots change itself; this covers the caches it cannot
 * see.
 */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeResolveCacheRootsListener implements ModuleRootListener {

  private final Project project;

  @Inject

  public HaxeResolveCacheRootsListener(Project project) {
    this.project = project;
  }

  @Override
  public void rootsChanged(ModuleRootEvent event) {
    HaxeResolveCaches.clear(project);
  }
}
