package com.intellij.plugins.haxe.runner.debugger.hxcpp.legacy;

import consulo.process.ExecutionException;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RunnerSettings;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.GenericProgramRunner;
import consulo.execution.ui.RunContentDescriptor;
import consulo.module.Module;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.execution.debug.XDebugProcess;
import consulo.xdebugger.XDebugProcessStarter;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import com.intellij.xdebugger.XSessionStartedResult;
import java.io.IOException;

/**
 * Debug runner for the legacy-HXCPP configuration: opens the listening socket
 * FIRST, then (unless remote) launches the debuggee with the
 * {@code -start_debugger} flags its {@code getState} appended, and accepts the
 * connection. In remote mode nothing is launched — the user starts the
 * debuggee themselves and a notification shows the port being listened on.
 */
public class LegacyHxcppDebugRunner extends GenericProgramRunner<RunnerSettings> {
  public static final String RUNNER_ID = "HaxeLegacyHxcppDebugRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof LegacyHxcppRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    LegacyHxcppRunConfiguration configuration = (LegacyHxcppRunConfiguration)environment.getRunProfile();
    Module module = configuration.requireModule();

    XDebugProcessStarter starter = new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) throws ExecutionException {
        try {
          LegacyHxcppDebugProcess debugProcess = new LegacyHxcppDebugProcess(session, module, configuration.getPort());
          if (configuration.isRemoteDebugging()) {
            debugProcess.info(HaxeDebuggerBundle.message("legacy.hxcpp.runner.listening", configuration.getPort()));
          }
          else {
            debugProcess.setExecutionResult(state.execute(environment.getExecutor(), LegacyHxcppDebugRunner.this));
          }
          debugProcess.start();
          return debugProcess;
        }
        catch (IOException e) {
          throw new ExecutionException(e.getMessage(), e);
        }
      }
    };
    // the session builder hands the descriptor back split-debugger-safely
    // (XDebugSession's own getRunContentDescriptor is deprecated)
    XSessionStartedResult started = XDebuggerManager.getInstance(environment.getProject())
      .newSessionBuilder(starter)
      .environment(environment)
      .startSession();
    return started.getRunContentDescriptor();
  }
}
