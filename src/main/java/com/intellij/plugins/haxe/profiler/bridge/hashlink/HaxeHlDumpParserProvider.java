package com.intellij.plugins.haxe.profiler.bridge.hashlink;

import consulo.annotation.component.ExtensionImpl;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.HaxeStreamDumpParser;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeSamplingProfilerData;
import com.intellij.plugins.haxe.profiler.hl.HlProfDumpTranslator;
import consulo.execution.profiler.ProfilerDumpFileParser;
import consulo.execution.profiler.ProfilerDumpParserProvider;

/**
 * Registers HashLink's {@code hlprofile.dump} with the profiler's snapshot
 * import ("Open Profiler Snapshot"). The dump's {@code .dump}
 * extension is generic, so the PROF magic the translator checks makes a
 * foreign file parse to a Failure instead of an error.
 */
// Consulo: the platform has no signature-based providers; the extension is not claimed
// exclusively and the translator's magic check rejects foreign dumps
@ExtensionImpl
public class HaxeHlDumpParserProvider implements ProfilerDumpParserProvider {

  @Override
  public String getId() {
    return "haxe.hashlink";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.hl.snapshot.name");
  }

  @Override
  public String getRequiredFileExtension() {
    return "dump";
  }

  @Override
  public ProfilerDumpFileParser createParser(Project project) {
    return new HaxeStreamDumpParser((in, file) -> HaxeSamplingProfilerData.from(HlProfDumpTranslator.translate(in), file).toProfilerData());
  }
}
