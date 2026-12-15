package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.execution.configuration.RunConfiguration;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RunnerSettings;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.ide.impl.idea.execution.process.ColoredProcessHandler;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.GenericProgramRunner;
import consulo.execution.ui.RunContentDescriptor;
import consulo.ide.impl.idea.util.net.NetUtils;
import consulo.execution.debug.XDebugProcess;
import consulo.xdebugger.XDebugProcessStarter;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import com.intellij.xdebugger.XSessionStartedResult;
import java.io.IOException;
import consulo.execution.debug.XDebugProcessStarter;

/**
 * The debug-session start dance shared by every DAP debugger, as a template:
 * validate the configuration (fail fast, before any UI is built), create the
 * {@link DapBackend} FIRST — it must be listening when the debuggee starts
 * connecting — then spawn the debuggee and hand both to a
 * {@link DapDebugProcess} through the session builder. Cleanup on any
 * failure: the spawned process is destroyed and the backend closed.
 *
 * A concrete runner supplies its configuration class, the backend and the
 * command line; everything else lives here.
 */
public abstract class DapDebugRunnerBase<C extends RunConfiguration, B extends DapBackend>
  extends GenericProgramRunner<RunnerSettings> {

  /** The configuration this runner keys on ({@code canRun} matches nothing else). */
  protected abstract Class<C> configurationClass();

  /** Fail-fast validation before anything is built (e.g. {@code requireModule()}). */
  protected abstract void validate(C configuration) throws ExecutionException;

  /** Builds the backend; a listening backend binds here, the others connect in {@link DapBackend#connect()}. */
  protected abstract B createBackend(C configuration) throws ExecutionException;

  /**
   * The debuggee invocation, including anything the backend contributes (env
   * vars, defines) — or null when the ADAPTER owns the debuggee (the web
   * adapters launch the browser themselves; nothing is spawned here).
   */
  protected abstract GeneralCommandLine createCommandLine(C configuration, B backend) throws ExecutionException;

  /** A loopback port free right now, for a debuggee or adapter that binds it next. */
  protected static int findFreePort() throws ExecutionException {
    // unavoidable race between probing here and the debuggee binding it; in
    // practice it binds immediately at startup and a collision just fails the session
    try {
      return NetUtils.findAvailableSocketPort();
    } catch (IOException e) {
      throw new ExecutionException("Cannot allocate a debug port: " + e.getMessage(), e);
    }
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && configurationClass().isInstance(profile);
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    C configuration = configurationClass().cast(environment.getRunProfile());
    validate(configuration);

    B backend = createBackend(configuration);

    ColoredProcessHandler debuggeeHandler;
    try {
      GeneralCommandLine commandLine = createCommandLine(configuration, backend);
      debuggeeHandler = commandLine != null ? new MostlySilentColoredProcessHandler(commandLine) : null;
    } catch (ExecutionException | RuntimeException e) {
      closeQuietly(backend);
      throw e;
    }
    if (debuggeeHandler != null) {
      ProcessTerminatedListener.attach(debuggeeHandler, environment.getProject());
      backend.debuggeeSpawned(debuggeeHandler);
    }

    try {
      // the session builder is the split-debugger-safe way to hand the
      // descriptor back to the execution manager (XDebugSession's own
      // getRunContentDescriptor is deprecated and logs an error)
      XSessionStartedResult started = XDebuggerManager.getInstance(environment.getProject())
        .newSessionBuilder(new XDebugProcessStarter() {
          @Override
          public XDebugProcess start(XDebugSession session) {
            // lightweight: the DAP conversation starts asynchronously in sessionInitialized()
            return new DapDebugProcess(session, backend, debuggeeHandler);
          }
        })
        .environment(environment)
        .startSession();
      return started.getRunContentDescriptor();
    } catch (ExecutionException | RuntimeException e) {
      if (debuggeeHandler != null) {
        debuggeeHandler.destroyProcess();
      }
      closeQuietly(backend);
      throw e;
    }
  }

  private static void closeQuietly(DapBackend backend) {
    try {
      backend.close();
    } catch (IOException ignored) {
      // teardown on a failed start; the original failure matters more
    }
  }
}
