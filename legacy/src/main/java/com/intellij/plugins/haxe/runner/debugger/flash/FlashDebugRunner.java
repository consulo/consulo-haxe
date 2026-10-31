package com.intellij.plugins.haxe.runner.debugger.flash;

import consulo.process.ExecutionException;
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
 * Debug runner for the dedicated Flash configuration: attaches the Flex
 * debugger (from the Flash/Flex plugin, an optional dependency) to the
 * configured swf. Keys on {@link FlashRunConfiguration} only.
 *
 * The flex-touching code lives in {@link HaxeFlashDebuggingUtil}, which is
 * only classloaded AFTER the plugin-presence check - keep it that way, or a
 * flex-less IDE throws NoClassDefFoundError instead of the readable message.
 */
public class FlashDebugRunner extends GenericProgramRunner<RunnerSettings> {
  public static final String RUNNER_ID = "HaxeFlashDebugRunner";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof FlashRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment environment)
    throws ExecutionException {
    FlashRunConfiguration configuration = (FlashRunConfiguration)environment.getRunProfile();
    Module module = configuration.requireModule();

    String flexSdkName = FlexPluginGate.requireFlexSdkName(configuration.getProject(), configuration.getFlexSdkName());

    String swfPath = configuration.resolveSwf().toString();
    String playerPath = configuration.effectiveFlashPlayerPath();
    List<String> sourceDirectories = HaxeActionBeforeRunTaskProvider.buildStepSourceDirectories(configuration);
    return HaxeFlashDebuggingUtil.getDescriptor(module, environment, swfPath, flexSdkName, playerPath, sourceDirectories);
  }
}
