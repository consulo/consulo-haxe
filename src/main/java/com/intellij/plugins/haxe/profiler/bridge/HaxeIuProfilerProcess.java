package com.intellij.plugins.haxe.profiler.bridge;

import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.Task;
import consulo.execution.profiler.AttachableTargetProcess;
import consulo.execution.profiler.CollapsedProfilerDumpWriter;
import consulo.execution.profiler.DataReady;
import consulo.execution.profiler.Failure;
import consulo.execution.profiler.ProfilerDumpFileParsingResult;
import consulo.execution.profiler.ProfilerDumpParserProvider;
import consulo.execution.profiler.ProfilerDumpWriter;
import consulo.execution.profiler.ProfilerProcess;
import consulo.execution.profiler.ProfilerState;
import consulo.execution.profiler.ProfilingFailed;
import consulo.execution.profiler.Success;
import consulo.execution.profiler.configuration.ProfilerConfigurationState;
import consulo.execution.profiler.BaseCallStackElement;
import consulo.execution.profiler.NewCallTreeOnlyProfilerData;
import consulo.execution.profiler.model.ThreadInfo;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.hashlink.HaxeHlDumpParserProvider;
import com.intellij.plugins.haxe.profiler.bridge.hxcpp.HaxeHxcppDumpParserProvider;
import com.intellij.plugins.haxe.profiler.bridge.js.HaxeJsCpuProfileParserProvider;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * One profiled Haxe run in the Profiler tool window: the tab shows the
 * platform's live-profiling placeholder while the run is on, then parses the
 * dump file in the background and swaps to the results — the lifecycle a
 * Java profiling session goes through. State is driven by the owning
 * capture: profiling at creation, {@link #captureFinished()} when the dump is
 * complete, {@link #captureFailed} when nothing usable arrived.
 * <p>
 * Consulo: the platform's {@code FileBasedProfilerProcess} reads its dump on
 * the TARGET process's termination; a Haxe capture completes on its own
 * signal (a stream drained, a report written), so the reading is driven
 * here. The dump is kept as a collapsed-stacks export for "Save snapshot".
 */
final class HaxeIuProfilerProcess extends ProfilerProcess<HaxeIuProfilerProcess.Target> {

  private static final Logger LOG = Logger.getInstance(HaxeIuProfilerProcess.class);

  /** Parsers for every dump kind a session tab can host, matched by file extension. */
  private static final List<ProfilerDumpParserProvider> PARSER_PROVIDERS = List.of(
    new HaxeHxtSessionParserProvider(),
    new HaxeHlDumpParserProvider(),
    new HaxeHxcppDumpParserProvider(),
    new HaxeJsCpuProfileParserProvider());

  private final File dumpFile;
  private final String configurationTypeId;
  private final long attachedTimestamp;
  private final AtomicBoolean read = new AtomicBoolean();

  static final class Target implements AttachableTargetProcess {
    private final String name;

    Target(String name) {
      this.name = name;
    }

    @Override
    public String getFullName() {
      return name;
    }

    /** The capture outlives the pid, and nothing attaches to it. */
    @Override
    public int getPid() {
      return 0;
    }
  }

  HaxeIuProfilerProcess(Project project, String displayName,
                        File dumpFile, String configurationTypeId) {
    super(project, new Target(displayName));
    this.dumpFile = dumpFile;
    this.configurationTypeId = configurationTypeId;
    this.attachedTimestamp = System.currentTimeMillis();
  }

  /** The dump file is complete — reads it on a pooled thread and swaps the tab to the parsed data. */
  void captureFinished() {
    if (!read.compareAndSet(false, true) || getProject().isDisposed()) return;
    new Task.Backgroundable(getProject(), HaxeProfilerBundle.messageValue("haxe.profiler.parse.progress"), true) {
      @Override
      public void run(ProgressIndicator indicator) {
        setState(readDump(indicator));
      }

      @Override
      @RequiredUIAccess
      public void onCancel() {
        setState(new ProfilingFailed(LocalizeValue.localizeTODO("Reading profiler results was cancelled")));
      }

      @Override
      public void onThrowable(Throwable throwable) {
        LOG.error("Failed to read profiler dump " + dumpFile, throwable);
        setState(new ProfilingFailed(LocalizeValue.of(String.valueOf(throwable.getMessage()))));
      }
    }.queue();
  }

  void captureFailed(String reason) {
    if (!read.compareAndSet(false, true)) return;
    setState(new ProfilingFailed(LocalizeValue.of(reason)));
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

  /** The capture ends with the process; there is no hook to stop it early. */
  @Override
  public boolean canStop() {
    return false;
  }

  private ProfilerState readDump(ProgressIndicator indicator) {
    ProfilerDumpParserProvider provider = providerFor(dumpFile);
    if (provider == null) {
      return new ProfilingFailed(HaxeProfilerBundle.messageValue("haxe.profiler.parse.failed", dumpFile.getName()));
    }
    ProfilerDumpFileParsingResult result = provider.createParser(getProject()).parse(dumpFile, indicator);
    return switch (result) {
      case Success success -> new DataReady(success.getData(), dumpWriter(success));
      case Failure failure -> new ProfilingFailed(
        failure.getMessage() == null
        ? HaxeProfilerBundle.messageValue("haxe.profiler.parse.failed", dumpFile.getName())
        : LocalizeValue.of(failure.getMessage()));
    };
  }

  // Consulo: upstream copied the raw dump (CopyFileDumpWriter); the platform's writer exports
  // the call tree as collapsed stacks
  @Nullable
  private ProfilerDumpWriter dumpWriter(Success success) {
    if (!(success.getData() instanceof NewCallTreeOnlyProfilerData data)) return null;
    return new CollapsedProfilerDumpWriter(data.getBuilder(), getTargetProcess().getFullName(), attachedTimestamp,
                                           BaseCallStackElement::fullName, ThreadInfo::getName);
  }

  @Nullable
  static ProfilerDumpParserProvider providerFor(File dump) {
    String name = dump.getName();
    for (ProfilerDumpParserProvider provider : PARSER_PROVIDERS) {
      if (name.endsWith("." + provider.getRequiredFileExtension())) return provider;
    }
    return null;
  }
}
