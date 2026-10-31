package com.intellij.plugins.haxe.runner.debugger.flash;

import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RunnerSettings;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.GenericProgramRunner;
import consulo.execution.ui.RunContentDescriptor;
import consulo.module.Module;
import com.intellij.plugins.haxe.v2.runconfig.HaxeActionBeforeRunTaskProvider;
import java.util.List;

/**
 * Debug runner for the dedicated AIR configuration: the Flex debugger (from
 * the Flash/Flex plugin, an optional dependency) waits while adl launches the
 * app, whose -debug swf connects back to it. Keys on
 * {@link AirRunConfiguration} only.
 *
 * The flex-touching code lives in {@link HaxeFlashDebuggingUtil}, which is
 * only classloaded AFTER the plugin-presence check - keep it that way, or a
 * flex-less IDE throws NoClassDefFoundError instead of the readable message.
 */
public class AirDebugRunner extends GenericProgramRunner<RunnerSettings> {
  public static final String RUNNER_ID = "HaxeAirDebugRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof AirRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    AirRunConfiguration configuration = (AirRunConfiguration)environment.getRunProfile();
    Module module = configuration.requireModule();

    String flexSdkName = FlexPluginGate.requireFlexSdkName(configuration.getProject(), configuration.getFlexSdkName());

    GeneralCommandLine adlCommandLine = configuration.createAdlCommandLine(true);
    List<String> sourceDirectories = HaxeActionBeforeRunTaskProvider.buildStepSourceDirectories(configuration);
    return HaxeFlashDebuggingUtil.getAirDescriptor(module, environment, flexSdkName, adlCommandLine, sourceDirectories);
  }
}
