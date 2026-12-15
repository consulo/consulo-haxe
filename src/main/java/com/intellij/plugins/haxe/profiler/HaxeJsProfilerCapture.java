package com.intellij.plugins.haxe.profiler;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.application.Application;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

/**
 * Captures a browser run's V8 CPU profile without run configurations
 * importing profiler classes: the launch starts a Chromium child with a
 * DevTools port, and this capture attaches over CDP and drives the
 * sampling profiler in periodic stop/start SEGMENTS streamed into
 * {@code sessionFile} — the live view follows the run, and a browser
 * closed by hand keeps every segment already collected. The only
 * implementation comes from the OPTIONAL profiler descriptor.
 */
// Consulo: an application service; the implementation lives in the profiler bridge
@ServiceAPI(ComponentScope.APPLICATION)
public interface HaxeJsProfilerCapture {

  @Nullable
  static HaxeJsProfilerCapture getInstance() {
    return Application.get().getInstance(HaxeJsProfilerCapture.class);
  }

  /**
   * One run's capture: connects to {@code debugPort} (retrying while the
   * browser starts), profiles the first page target and shows the profiler
   * session tab. {@code contentRoot} and {@code baseUrl} locate the served
   * scripts' source maps, so sampled positions map back to the .hx sources;
   * either may be null (an external URL run has no local scripts).
   */
  @Nullable
  Handle start(Project project, String displayName, Path sessionFile,
               int debugPort, int samplingIntervalUs, @Nullable Path contentRoot, @Nullable String baseUrl);

  /** Null-safe form of {@link #start}: null without the profiler module too. */
  @Nullable
  static Handle startCapture(Project project, String displayName, Path sessionFile,
                             int debugPort, int samplingIntervalUs, @Nullable Path contentRoot, @Nullable String baseUrl) {
    HaxeJsProfilerCapture capture = getInstance();
    return capture == null ? null
                           : capture.start(project, displayName, sessionFile, debugPort, samplingIntervalUs, contentRoot, baseUrl);
  }

  interface Handle {
    /**
     * Collects the final segment and opens the session; must run while the
     * browser still lives (the Stop action calls it before the kill).
     * Bounded — a wedged browser cannot hang the stop.
     */
    void finishCapture();

    /** The browser died without a stop: finalizes the session with the segments already streamed. */
    void connectionLost();
  }
}
