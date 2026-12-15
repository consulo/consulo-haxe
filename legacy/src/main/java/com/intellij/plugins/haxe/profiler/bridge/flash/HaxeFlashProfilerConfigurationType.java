package com.intellij.plugins.haxe.profiler.bridge.flash;

import consulo.configurable.UnnamedConfigurable;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;

/**
 * The "Flash Profiler" entry of the IU Run-with-Profiler executor: an AIR
 * launch in the DEBUGGER runtime (adl without -nodebug) whose swf carries
 * {@code -D advanced-telemetry}. The runtime streams its own telemetry
 * (frames, render spans, sampler stacks at its fixed ~1 ms rate, memory and
 * GC) to the IDE, which transcodes it while the program runs.
 */
public class HaxeFlashProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeFlashProfilerConfigurationState> {

  public static final String ID = "HaxeFlashProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getDisplayName() {
    return HaxeProfilerBundle.message("haxe.profiler.flash.configuration.name");
  }

  @Override
  protected HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.FLASH;
  }

  @Override
  protected String stateElementName() {
    return "haxeFlashProfiler";
  }

  @Override
  public HaxeFlashProfilerConfigurationState getTemplateState() {
    return new HaxeFlashProfilerConfigurationState(getDisplayName());
  }

  @Override
  public HaxeFlashProfilerConfigurationState copyState(HaxeFlashProfilerConfigurationState state) {
    return new HaxeFlashProfilerConfigurationState(state.getDisplayName());
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeFlashProfilerConfigurationState state) {
    return new HaxeFlashProfilerConfigurable();
  }
}
