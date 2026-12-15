package com.intellij.plugins.haxe.profiler.bridge;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicator;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeSamplingProfilerData;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeTracyProfilerData;
import com.intellij.plugins.haxe.profiler.hxt.HxtCapture;
import com.intellij.plugins.haxe.profiler.hxt.HxtSessionTranslator;
import consulo.execution.profiler.Failure;
import consulo.execution.profiler.ProfilerDumpFileParser;
import consulo.execution.profiler.ProfilerDumpFileParsingResult;
import consulo.execution.profiler.ProfilerDumpParserProvider;
import consulo.execution.profiler.Success;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;

/**
 * Registers captured HXTS sessions ({@code .hxtsession}) with the
 * snapshot import. The container version decides the view: v1 holds sampled
 * telemetry frames (opened as sampled data), v5 and v6 exact tracy zone
 * captures (opened as zone data). Both get the stock views plus the Haxe
 * Call Chart.
 */
@ExtensionImpl
public class HaxeHxtSessionParserProvider implements ProfilerDumpParserProvider {

  @Override
  public String getId() {
    return "haxe.hxtsession";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.hxt.snapshot.name");
  }

  @Override
  public String getRequiredFileExtension() {
    return "hxtsession";
  }

  /** Consulo: the extension is Haxe's own, so opening such a file shows the snapshot. */
  @Override
  public boolean isExclusiveExtension() {
    return true;
  }

  @Override
  public ProfilerDumpFileParser createParser(Project project) {
    return new HxtSessionFileParser();
  }

  private static final class HxtSessionFileParser implements ProfilerDumpFileParser {
    @Override
    public ProfilerDumpFileParsingResult parse(File file, ProgressIndicator indicator) {
      // zone captures are served FROM the file (they are too big to load
      // whole), so the translator takes the path rather than a stream
      try {
        HxtCapture capture = HxtSessionTranslator.translateCapture(file.toPath());
        return new Success(switch (capture) {
          // the file rides along: a still-live capture of it renders the self-refreshing view
          case HxtCapture.Samples samples -> HaxeSamplingProfilerData.from(samples.snapshot(), file.toPath()).toProfilerData();
          case HxtCapture.Zones zones -> HaxeTracyProfilerData.from(zones.store()).toProfilerData();
        });
      }
      catch (IOException e) {
        return new Failure(HaxeProfilerBundle.message("haxe.profiler.parse.failed", e.getMessage()));
      }
    }

    @Override
    public @Nullable String getHelpId() {
      return null;
    }
  }
}
