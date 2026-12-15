package com.intellij.plugins.haxe.profiler.bridge.js;

import consulo.annotation.component.ExtensionImpl;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.HaxeStreamDumpParser;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeSamplingProfilerData;
import com.intellij.plugins.haxe.profiler.js.CpuProfileTranslator;
import consulo.execution.profiler.ProfilerDumpFileParser;
import consulo.execution.profiler.ProfilerDumpParserProvider;

/**
 * Registers imported V8 {@code .cpuprofile} files (Chrome DevTools saves,
 * CDP {@code Profiler.stop} output) with the snapshot import. Opens as sampled data with the stock views plus
 * the Haxe Call Chart; positions point at the generated JavaScript.
 */
@ExtensionImpl
public class HaxeJsCpuProfileParserProvider implements ProfilerDumpParserProvider {

  @Override
  public String getId() {
    return "haxe.cpuprofile";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.js.snapshot.name");
  }

  @Override
  public String getRequiredFileExtension() {
    return "cpuprofile";
  }

  @Override
  public ProfilerDumpFileParser createParser(Project project) {
    return new HaxeStreamDumpParser((in, file) -> HaxeSamplingProfilerData.from(CpuProfileTranslator.translate(in), file).toProfilerData());
  }
}
