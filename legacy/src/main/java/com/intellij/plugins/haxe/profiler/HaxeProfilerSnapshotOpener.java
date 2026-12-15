package com.intellij.plugins.haxe.profiler;

import consulo.application.ApplicationManager;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

/**
 * Opens a profiler snapshot file in a viewer. The only implementation is the
 * IU profiler bridge, registered from the OPTIONAL profiler descriptor — on
 * IDEs without the profiler module {@link #getInstance()} is null and callers
 * fall back to revealing the file.
 */
public interface HaxeProfilerSnapshotOpener {

  @Nullable
  static HaxeProfilerSnapshotOpener getInstance() {
    return ApplicationManager.getApplication().getService(HaxeProfilerSnapshotOpener.class);
  }

  /** Parses and shows the snapshot in the Profiler tool window. */
  void open(Project project, Path snapshot);
}
