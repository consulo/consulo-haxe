package com.intellij.plugins.haxe.profiler.bridge;

import consulo.application.progress.ProgressIndicator;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.hashlink.HaxeHlDumpParserProvider;
import com.intellij.plugins.haxe.profiler.bridge.hxcpp.HaxeHxcppDumpParserProvider;
import consulo.execution.profiler.FileBasedProfilerProcess;
import com.intellij.profiler.api.Attached;
import com.intellij.profiler.api.CopyFileDumpWriter;
import consulo.execution.profiler.ProfilerDumpFileParsingResult;
import consulo.execution.profiler.ProfilerDumpParserProvider;
import consulo.execution.profiler.ProfilerDumpWriter;
import com.intellij.profiler.api.ProfilerError;
import consulo.execution.profiler.ProfilerState;
import com.intellij.profiler.api.ProfilerTargetProcess;
import consulo.execution.profiler.configuration.ProfilerConfigurationState;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.List;

/**
 * One profiled Haxe run in the Profiler tool window: the tab shows the
 * platform's live-profiling placeholder (duration timer, stop-the-target
 * hint) while the run is on, then parses the dump file in the background
 * and swaps to the results — the lifecycle a Java profiling session goes
 * through. State is driven by the owning capture: attached at creation,
 * {@link #captureFinished()} when the dump is complete,
 * {@link #captureFailed} when nothing usable arrived.
 */
final class HaxeIuProfilerProcess extends FileBasedProfilerProcess<HaxeIuProfilerProcess.Target> {

  /** Parsers for every dump kind a session tab can host, matched by file extension. */
  private static final List<ProfilerDumpParserProvider> PARSER_PROVIDERS = List.of(
    new HaxeHxtSessionParserProvider(),
    new HaxeHlDumpParserProvider(),
    new HaxeHxcppDumpParserProvider());

  private final String configurationTypeId;
  private final long attachedTimestamp;

  static final class Target implements ProfilerTargetProcess {
    private final String name;

    Target(String name) {
      this.name = name;
    }

    @Override
    public String getFullName() {
      return name;
    }
  }

  HaxeIuProfilerProcess(Project project, String displayName,
                        File dumpFile, String configurationTypeId) {
    super(project, new Target(displayName), dumpFile);
    this.configurationTypeId = configurationTypeId;
    this.attachedTimestamp = System.currentTimeMillis();
  }

  /** Flips the tab to the live-profiling placeholder; must precede the finish/fail calls. */
  void markAttached() {
    changeStateAndNotifyAsync(Attached.INSTANCE);
  }

  /** The dump file is complete — reads it on a pooled thread and swaps the tab to the parsed data. */
  void captureFinished() {
    onTargetProcessTerminated();
  }

  void captureFailed(String reason) {
    changeStateAndNotifyAsync(new ProfilerError(reason));
  }

  @Override
  public ProfilerConfigurationState getProfilerConfiguration() {
    return HaxeProfilerConfigurations.stateFor(configurationTypeId);
  }

  @Override
  public long getAttachedTimestamp() {
    return attachedTimestamp;
  }

  @Override
  public @Nullable String getHelpId() {
    return null;
  }

  @Override
  public boolean canBeStopped() {
    // the capture ends with the process; there is no hook to stop it early
    return false;
  }

  @Override
  protected ProfilerState readPreparedDump(File dump, ProgressIndicator indicator) {
    ProfilerDumpParserProvider provider = providerFor(dump);
    if (provider == null) {
      return new ProfilerError(HaxeProfilerBundle.message("haxe.profiler.parse.failed", dump.getName()));
    }
    ProfilerDumpFileParsingResult result = provider.createParser(getProject()).parse(dump, indicator);
    String targetName = getTargetProcess().getFullName();
    String extension = provider.getRequiredFileExtension();
    ProfilerDumpWriter writer = new CopyFileDumpWriter(dump, targetName, attachedTimestamp, extension);
    return asProfilerState(result, writer);
  }

  @Nullable
  private static ProfilerDumpParserProvider providerFor(File dump) {
    String name = dump.getName();
    for (ProfilerDumpParserProvider provider : PARSER_PROVIDERS) {
      if (name.endsWith("." + provider.getRequiredFileExtension())) return provider;
    }
    return null;
  }
}
