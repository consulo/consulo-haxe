package com.intellij.plugins.haxe.profiler.bridge.hxcpp;

import consulo.annotation.component.ExtensionImpl;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.HaxeStreamDumpParser;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeHxcppProfilerData;
import com.intellij.plugins.haxe.profiler.hxcpp.HxcppProfileTranslator;
import consulo.execution.profiler.ProfilerDumpFileParser;
import consulo.execution.profiler.ProfilerDumpParserProvider;

/**
 * Registers hxcpp profiler reports with the snapshot import. The report
 * ({@code cpp.vm.Profiler.start/stop} in a {@code -debug -D HXCPP_PROFILER}
 * build) is headerless text, so routing is by the {@code .hxcppprof}
 * extension, the file name to pass to {@code Profiler.start()}. A foreign
 * text file fails the parse with the offending line.
 */
@ExtensionImpl
public class HaxeHxcppDumpParserProvider implements ProfilerDumpParserProvider {

  @Override
  public String getId() {
    return "haxe.hxcpp";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.hxcpp.snapshot.name");
  }

  @Override
  public String getRequiredFileExtension() {
    return "hxcppprof";
  }

  /** Consulo: the extension is Haxe's own, so opening such a file shows the snapshot. */
  @Override
  public boolean isExclusiveExtension() {
    return true;
  }

  @Override
  public ProfilerDumpFileParser createParser(Project project) {
    return new HaxeStreamDumpParser((in, file) -> HaxeHxcppProfilerData.from(HxcppProfileTranslator.translate(in), file));
  }
}
