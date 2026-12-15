package com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.HaxeProfilerExecutorSupport;
import com.intellij.plugins.haxe.profiler.HaxeProfilerProcessUi;
import com.intellij.plugins.haxe.profiler.HaxeProfilingNotifier;
import com.intellij.plugins.haxe.profiler.HaxeTelemetryCapture;
import com.intellij.plugins.haxe.profiler.HaxeTracyCapture;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableFragment;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import consulo.execution.configuration.CommandLineState;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.executor.Executor;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.project.DumbService;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;

/**
 * An HXCPP (IntelliJ debug server) run/debug configuration: exactly the
 * shared executable configuration. For debugging, the executable must have
 * been compiled with {@code -debug} and {@code -lib
 * intellij-hxcpp-debug-server}. No host/port settings: the IDE listens on an
 * ephemeral loopback port per session and hands it to the debuggee through
 * env vars, so nothing is baked into the build and concurrent sessions never
 * collide. A build with the library runs normally outside the debugger (the
 * server makes one quick connect attempt and stays out of the way).
 */
public class HxcppIntellijRunConfiguration extends DapExecutableRunConfigurationBase implements HaxeProfilableRunConfiguration {

  /** The report the injected profiling bootstrap writes beside the executable. */
  public static final String PROFILER_DUMP_FILE_NAME = "hxcppprofile.hxcppprof";
  /** The telemetry session the IDE receiver persists beside the executable. */
  public static final String TELEMETRY_SESSION_FILE_NAME = "hxcppprofile.hxtsession";

  public HxcppIntellijRunConfiguration(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return List.of(new DapExecutableFragment());
  }

  @Override
  public Lane profilingLane() {
    return Lane.HXCPP;
  }

  @Override
  public boolean isProfilingReady() {
    return !DumbService.isDumb(getProject()) && expectedDumpPath() != null;
  }

  /**
   * Where a profiling run's report appears: the before-launch compile bakes
   * this ABSOLUTE path into the injected bootstrap, so the executable's
   * working directory cannot displace it. Null while no executable is
   * configured or resolvable yet.
   */
  @Nullable
  public Path expectedDumpPath() {
    Path executable = resolveExecutableOrNull();
    Path parent = executable == null ? null : executable.getParent();
    return parent == null ? null : parent.resolve(PROFILER_DUMP_FILE_NAME);
  }

  @Override
  public RunProfileState getState(Executor executor, ExecutionEnvironment env) throws ExecutionException {
    requireModule();
    Path dumpPath = expectedDumpPath();
    // non-null exactly when the "Run with Profiler" executor launched us
    // with the hxcpp profiler configuration selected (the additions themselves
    // go into the before-launch compile, not this command line)
    boolean profiling = dumpPath != null
                        && HaxeProfilerExecutorSupport.hxcppProfilingAdditions(executor, dumpPath) != null;
    // the telemetry capture (samples with a time axis) supersedes the text
    // report when the receiver opens; the report stays the fallback outcome
    HaxeTelemetryCapture.Handle capture = profiling
                                          ? HaxeTelemetryCapture.startCapture(getProject(), getName(), dumpPath.resolveSibling(TELEMETRY_SESSION_FILE_NAME), Lane.HXCPP)
                                          : null;
    // the tracy entry: exact zones, no bootstrap - the receiver connects to
    // the client listening on the port we assign
    boolean tracy = dumpPath != null && HaxeProfilerExecutorSupport.hxcppTracyAdditions(executor) != null;
    HaxeTracyCapture.Handle tracyCapture = tracy
                                           ? HaxeTracyCapture.startCapture(getProject(), getName(), dumpPath.resolveSibling(TELEMETRY_SESSION_FILE_NAME), executor)
                                           : null;
    // the Process CPU curve needs the scheduler's context switches, which
    // tracy's system tracing only streams from a privileged process
    boolean elevated = tracy && HaxeProfilerExecutorSupport.hxcppTracyElevated(executor);
    // Consulo: a plain CommandLineState in place of upstream's DapCommandLineRunningState
    return new CommandLineState(env) {
      @Override
      protected ProcessHandler startProcess() throws ExecutionException {
        GeneralCommandLine commandLine = profiledCommandLine(capture, tracyCapture);
        ProcessHandler handler = startProcessHandler(elevated ? elevatedCommandLine(commandLine) : commandLine);
        ProcessTerminatedListener.attach(handler, getProject());
        if (capture != null || tracyCapture != null) {
          handler.addProcessListener(new ProcessListener() {
            @Override
            public void processTerminated(ProcessEvent event) {
              if (capture != null) capture.processExited();
              if (tracyCapture != null) tracyCapture.processExited();
            }
          });
        }
        else if (profiling) {
          // the telemetry receiver could not open - the text report written
          // at exit is still a full profiling result
          HaxeProfilerProcessUi.Session session = HaxeProfilerProcessUi.notifyAttached(getProject(), getName(), dumpPath);
          HaxeProfilingNotifier.watch(getProject(), handler, dumpPath, "haxe.profiler.hxcpp.dump.missing", session);
        }
        return handler;
      }
    };
  }

  /**
   * The command started through the platform's sudo support (pkexec/sudo on
   * Linux, UAC on Windows; the prompt appears at launch). Declining the
   * prompt fails the launch the same way any start failure does.
   */
  // Consulo: GeneralCommandLine.withSudo in place of IntelliJ's ElevationService
  private static GeneralCommandLine elevatedCommandLine(GeneralCommandLine commandLine) {
    return commandLine.withSudo(HaxeProfilerBundle.message("haxe.profiler.tracy.elevation.prompt"));
  }

  /** The run command line, handing each active capture its endpoint through the lane's env var. */
  private GeneralCommandLine profiledCommandLine(HaxeTelemetryCapture.@Nullable Handle telemetry,
                                                 HaxeTracyCapture.@Nullable Handle tracy) throws ExecutionException {
    GeneralCommandLine commandLine = createCommandLine();
    if (telemetry != null) {
      commandLine.withEnvironment(HaxeTelemetryCapture.ENDPOINT_ENV_VAR, "127.0.0.1:" + telemetry.port());
    }
    if (tracy != null) {
      commandLine.withEnvironment(HaxeTracyCapture.PORT_ENV_VAR, String.valueOf(tracy.port()));
      commandLine.withEnvironment(HaxeTracyCapture.NO_EXIT_ENV_VAR, "1");
    }
    return commandLine;
  }
}
