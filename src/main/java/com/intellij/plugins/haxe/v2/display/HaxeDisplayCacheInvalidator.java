package com.intellij.plugins.haxe.v2.display;

import jakarta.inject.Inject;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeCompilationServerListener;
import consulo.annotation.component.TopicImpl;
import consulo.annotation.component.ComponentScope;

/**
 * Clears every compiler-derived cache when the compilation server's state
 * changes. A restarted server has an EMPTY module cache, so blueprints, usage
 * verdicts, the record of compiled contexts and the metadata registry all
 * describe a process that no longer exists. Dropping the PSI caches also
 * discards resolve results computed while the old server, or a broken
 * compile, made members look unresolved.
 */
@TopicImpl(ComponentScope.PROJECT)
public class HaxeDisplayCacheInvalidator implements HaxeCompilationServerListener {

  private final Project project;

  @Inject

  public HaxeDisplayCacheInvalidator(Project project) {
    this.project = project;
  }

  @Override
  public void serverStateChanged() {
    // delivered on the EDT (see the topic contract), as the clear requires
    HaxeCompilerCaches.clearAndRehighlight(project, "haxe: compilation server state changed");
  }
}
