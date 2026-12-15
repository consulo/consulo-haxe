package com.intellij.plugins.haxe.profiler.bridge;

import consulo.annotation.component.ServiceImpl;
import consulo.project.Project;
import com.intellij.plugins.haxe.profiler.HaxeProfilerProcessUi;
import com.intellij.plugins.haxe.profiler.HaxeProfilerSnapshotOpener;
import jakarta.inject.Singleton;

import java.nio.file.Path;

/**
 * Shows a finished snapshot in the Profiler tool window.
 * <p>
 * Consulo: the platform's snapshot import is internal API, so the snapshot
 * opens as an already-finished profiler process tab, parsed by the same Haxe
 * providers the import would pick by extension.
 */
@Singleton
@ServiceImpl
public class HaxeIuSnapshotOpener implements HaxeProfilerSnapshotOpener {

  @Override
  public void open(Project project, Path snapshot) {
    HaxeProfilerProcessUi.Session session = new HaxeIuProfilerProcessUi()
      .attached(project, snapshot.getFileName().toString(), snapshot);
    if (session != null) {
      session.dataReady();
    }
  }
}
