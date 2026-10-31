package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import consulo.process.ExecutionException;
import consulo.execution.executor.Executor;
import consulo.execution.configuration.RunProfile;
import consulo.process.ProcessHandler;
import consulo.execution.test.sm.SMTestRunnerConnectionUtil;
import consulo.execution.test.sm.runner.SMRunnerConsolePropertiesProvider;
import consulo.execution.test.sm.runner.SMTRunnerConsoleProperties;
import consulo.execution.ui.ExecutionConsole;
import consulo.logging.Logger;
import consulo.ide.impl.idea.openapi.util.Disposer;
import org.jspecify.annotations.Nullable;
import consulo.disposer.Disposer;

/**
 * SM test console for debugged test runs. A run profile that provides SM
 * console properties (a test run configuration) gets an SM test console
 * attached to the debuggee's process handler as the session console: the
 * TeamCity service messages on the debuggee's stdout drive the test tree
 * exactly as in a plain test run, while breakpoints work through the DAP
 * session. The platform attaches the session console BEFORE calling
 * {@code startNotify()} on the session's process handler, so the SM converter
 * sees the full lifecycle (startNotified, output, processTerminated).
 */
public final class DapTestConsoles {
  private static final Logger LOG = Logger.getInstance(DapTestConsoles.class);

  private DapTestConsoles() {
  }

  /** The SM console for a test-run profile, attached to {@code processHandler}; null for any other profile. */
  public static @Nullable ExecutionConsole createTestConsole(@Nullable RunProfile profile,
                                                             Executor executor,
                                                             ProcessHandler processHandler) {
    if (!(profile instanceof SMRunnerConsolePropertiesProvider provider)) {
      return null;
    }
    SMTRunnerConsoleProperties properties = provider.createTestConsoleProperties(executor);
    try {
      return SMTestRunnerConnectionUtil.createAndAttachConsole(
        properties.getTestFrameworkName(), processHandler, properties);
    } catch (ExecutionException e) {
      LOG.warn("SM test console could not be created; falling back to the plain console", e);
      // on success the console owns the properties; without one, nobody does
      Disposer.dispose(properties);
      return null;
    }
  }
}
