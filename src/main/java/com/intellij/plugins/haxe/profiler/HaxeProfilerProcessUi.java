package com.intellij.plugins.haxe.profiler;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.application.Application;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

/**
 * The Profiler tool window's view of a live profiled run, without run
 * configurations importing profiler classes. Attaching opens a process tab
 * showing the platform's live-profiling placeholder (duration timer) and
 * its green "Profiler attached" balloon on the tool window button; the
 * session then swaps the SAME tab to the parsed results when the dump
 * completes — the lifecycle a Java profiling session gets. The only
 * implementation comes from the OPTIONAL profiler descriptor.
 */
// Consulo: an application service; the implementation lives in the profiler bridge
@ServiceAPI(ComponentScope.APPLICATION)
public interface HaxeProfilerProcessUi {

  /** One profiled run's tab in the Profiler tool window. */
  interface Session {
    /** The dump file is complete: parses it in the background and swaps the tab to the results. */
    void dataReady();

    /** Nothing usable was captured; the tab shows the reason. */
    void failed(String reason);
  }

  /** Opens the process tab for a run whose dump will appear at {@code dumpFile}. */
  @Nullable
  Session attached(Project project, String displayName, Path dumpFile);

  /** Null-safe form of {@link #attached}: null without the profiler module too. */
  @Nullable
  static Session notifyAttached(Project project, String displayName, Path dumpFile) {
    HaxeProfilerProcessUi ui = Application.get().getInstance(HaxeProfilerProcessUi.class);
    return ui == null ? null : ui.attached(project, displayName, dumpFile);
  }
}
