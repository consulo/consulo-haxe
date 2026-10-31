package com.intellij.plugins.haxe.profiler.bridge.hashlink;

import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.HaxeStreamDumpParser;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeSamplingProfilerData;
import com.intellij.plugins.haxe.profiler.hl.HlProfDumpTranslator;
import consulo.execution.profiler.ProfilerDumpFileParser;
import com.intellij.profiler.api.SignatureBasedProfilerDumpParserProvider;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Registers HashLink's {@code hlprofile.dump} with the IU profiler's snapshot
 * import ("Open Profiler Snapshot" and drag-and-drop). The dump's {@code .dump}
 * extension is generic, so the PROF magic doubles as the file signature and a
 * foreign file parses to a Failure instead of an error.
 */
public class HaxeHlDumpParserProvider implements SignatureBasedProfilerDumpParserProvider {

  @Override
  public String getId() {
    return "haxe.hashlink";
  }

  @Override
  public String getName() {
    return HaxeProfilerBundle.message("haxe.profiler.hl.snapshot.name");
  }

  @Override
  public String getRequiredFileExtension() {
    return "dump";
  }

  @Override
  public List<byte[]> getSupportedFileSignatures() {
    return List.of("PROF".getBytes(StandardCharsets.US_ASCII));
  }

  @Override
  public ProfilerDumpFileParser createParser(Project project) {
    return new HaxeStreamDumpParser((in, file) -> HaxeSamplingProfilerData.from(HlProfDumpTranslator.translate(in), file));
  }
}
