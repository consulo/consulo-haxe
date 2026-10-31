package com.intellij.plugins.haxe.profiler.bridge;

import consulo.application.progress.ProgressIndicator;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.execution.profiler.Failure;
import consulo.execution.profiler.ProfilerData;
import consulo.execution.profiler.ProfilerDumpFileParser;
import consulo.execution.profiler.ProfilerDumpFileParsingResult;
import consulo.execution.profiler.Success;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

/**
 * A snapshot parser that reads the whole dump through one stream the
 * platform's cancel button can interrupt; a read failure becomes a
 * {@link Failure} naming the cause instead of an error.
 */
public final class HaxeStreamDumpParser implements ProfilerDumpFileParser {

  /**
   * Translates the dump into the data the profiler tool window shows. {@code file} is the dump's own path;
   * frame navigation uses it to pick the sources of the build the dump came from.
   */
  public interface Reader {
    ProfilerData read(InputStream in, Path file) throws IOException;
  }

  private final Reader reader;

  public HaxeStreamDumpParser(Reader reader) {
    this.reader = reader;
  }

  @Override
  public ProfilerDumpFileParsingResult parse(File file, ProgressIndicator indicator) {
    try (InputStream in = new CancellableStream(new BufferedInputStream(Files.newInputStream(file.toPath())), indicator)) {
      return new Success(reader.read(in, file.toPath()));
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
