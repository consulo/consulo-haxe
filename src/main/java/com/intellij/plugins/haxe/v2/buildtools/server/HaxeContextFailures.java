package com.intellij.plugins.haxe.v2.buildtools.server;

import com.intellij.plugins.haxe.v2.buildtools.HaxeLastFailures;
import consulo.project.Project;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * The last failed compiler request per container. A build context that fails
 * to compile, for example because a define override breaks a library,
 * silently disables every compiler-backed feature. This store makes such a
 * failure visible: the display service records the outcome of each request
 * and of the context warm-up compile, and the tool window shows the failure
 * in the Compilation server row.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeContextFailures extends HaxeLastFailures {
  private final Project project;

  @Inject
  public HaxeContextFailures(Project project) {
    super(project);
    this.project = project;
  }

  public static HaxeContextFailures getInstance(Project project) {
    return project.getService(HaxeContextFailures.class);
  }

  /** Drops the failures of every container the given server serves. They describe a process that no longer runs. */
  public void clearForServer(String serverId) {
    for (String containerId : failingKeys()) {
      if (serverId.equals(HaxeCompilationServerManager.serverIdFor(project, containerId))) {
        record(containerId, null);
      }
    }
  }
}
