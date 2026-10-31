package com.intellij.plugins.haxe.v2.testing.run;

import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RunnerSettings;
import consulo.execution.debug.DefaultDebugExecutor;
import com.intellij.execution.process.NopProcessHandler;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.GenericProgramRunner;
import consulo.execution.test.sm.SMTestRunnerConnectionUtil;
import consulo.execution.test.sm.runner.SMTRunnerConsoleProperties;
import consulo.execution.test.ui.BaseTestsOutputConsoleView;
import consulo.execution.ui.RunContentDescriptor;
import consulo.application.ReadAction;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import consulo.module.Module;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.config.HaxeTarget;
import com.intellij.plugins.haxe.runner.debugger.flash.HaxeFlashDebuggingUtil;
import com.intellij.plugins.haxe.runner.debugger.flash.FlexPluginGate;
import com.intellij.plugins.haxe.v2.testing.run.HaxeTestLaunchPlanner.Plan;
import java.util.List;

/**
 * Debug executor for flash-family unit-test configurations — registered ahead
 * of {@link HaxeTestDebugRunner} and claiming only the FLASH launch target,
 * which fdb hosts instead of a DAP adapter: fdb waits, adl launches the
 * {@code -debug} tests swf (default mode, no {@code -nodebug}), and the swf
 * dials fdb as it starts. In that mode the app's traces — the TeamCity test
 * protocol included — arrive on fdb's console instead of process stdout, so
 * the session console is an SM test console fed from those relayed lines
 * (see {@code HaxeFlashDebuggingUtil.getAirTestDescriptor}).
 *
 * The flex-touching code stays behind {@link FlexPluginGate}; keep it that
 * way, or a flex-less IDE throws NoClassDefFoundError instead of the readable
 * message.
 */
public class HaxeTestFlashDebugRunner extends GenericProgramRunner<RunnerSettings> {

  public static final String RUNNER_ID = "HaxeTestFlashDebugRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId)
           && profile instanceof HaxeTestRunConfiguration configuration
           && launchesFlash(configuration);
  }

  private static boolean launchesFlash(HaxeTestRunConfiguration configuration) {
    String buildFilePath = configuration.getBuildFilePath();
    if (StringUtil.isEmptyOrSpaces(buildFilePath)) return false;
    // runner selection happens on the EDT and on background threads alike
    HaxeTarget target = HaxeReadActions.compute(() -> HaxeTestLaunchPlanner.launchTarget(configuration.getProject(), buildFilePath));
    return target == HaxeTarget.FLASH;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    HaxeTestRunConfiguration configuration = (HaxeTestRunConfiguration)environment.getRunProfile();
    String flexSdkName = FlexPluginGate.requireFlexSdkName(configuration.getProject());
    Module module = HaxeTestRunConfigurations.buildFileModule(configuration);
    if (module == null) {
      throw new ExecutionException(HaxeBundle.message("haxe.test.debug.no.module"));
    }

    Plan plan = ReadAction.computeBlocking(() -> HaxeTestLaunchPlanner.planForDebug(configuration));
    GeneralCommandLine adlCommandLine = new GeneralCommandLine(plan.command())
      .withWorkDirectory(plan.workDirectory());
    List<String> sourceDirectories = HaxeTestRunConfigurations.sourceDirectories(configuration);

    // the test console: an SM view attached to a synthetic handler the debug
    // session feeds fdb's relayed trace lines into (fdb owns the real process)
    NopProcessHandler testOutputSink = new NopProcessHandler();
    SMTRunnerConsoleProperties properties = configuration.createTestConsoleProperties(environment.getExecutor());
    BaseTestsOutputConsoleView testConsole = SMTestRunnerConnectionUtil.createAndAttachConsole(
      HaxeTestRunConfiguration.TEST_FRAMEWORK_NAME, testOutputSink, properties);
    testOutputSink.startNotify();

    return HaxeFlashDebuggingUtil.getAirTestDescriptor(
      module, environment, flexSdkName, adlCommandLine, sourceDirectories, testConsole, testOutputSink);
  }
}
