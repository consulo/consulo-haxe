package com.intellij.plugins.haxe.profiler.bridge.hxcpp;

import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.HaxeStreamDumpParser;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeHxcppProfilerData;
import com.intellij.plugins.haxe.profiler.hxcpp.HxcppProfileTranslator;
import consulo.execution.profiler.ProfilerDumpFileParser;
import consulo.execution.profiler.ProfilerDumpParserProvider;


/**
 * Registers hxcpp profiler reports with the IU snapshot import. The report
 * ({@code cpp.vm.Profiler.start/stop} in a {@code -debug -D HXCPP_PROFILER}
 * build) is headerless text, so routing is by the {@code .hxcppprof}
 * extension, the file name to pass to {@code Profiler.start()}. A foreign
 * text file fails the parse with the offending line.
 */
public class HaxeHxcppDumpParserProvider implements ProfilerDumpParserProvider {

  @Override
  public String getId() {
    return "haxe.hxcpp";
  }

  @Override
  public String getName() {
    return HaxeProfilerBundle.message("haxe.profiler.hxcpp.snapshot.name");
  }

  @Override
  public String getRequiredFileExtension() {
    return "hxcppprof";
  }

  @Override
  public ProfilerDumpFileParser createParser(Project project) {
    return new HaxeStreamDumpParser((in, file) -> HaxeHxcppProfilerData.from(HxcppProfileTranslator.translate(in), file));
  }
}
