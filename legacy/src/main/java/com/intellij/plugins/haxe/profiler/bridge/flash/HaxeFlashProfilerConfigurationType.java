package com.intellij.plugins.haxe.profiler.bridge.flash;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.UnnamedConfigurable;
import consulo.localize.LocalizeValue;

/**
 * The "Flash Profiler" entry of the Run-with-Profiler executor: an AIR
 * launch in the DEBUGGER runtime (adl without -nodebug) whose swf carries
 * {@code -D advanced-telemetry}. The runtime streams its own telemetry
 * (frames, render spans, sampler stacks at its fixed ~1 ms rate, memory and
 * GC) to the IDE, which transcodes it while the program runs.
 */
@ExtensionImpl
public class HaxeFlashProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeFlashProfilerConfigurationState> {
  public static final String ID = "HaxeFlashProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.flash.configuration.name");
  }

  @Override
  public HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.FLASH;
  }

  @Override
  public HaxeFlashProfilerConfigurationState getTemplateState() {
    return new HaxeFlashProfilerConfigurationState(getDisplayName().get());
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
