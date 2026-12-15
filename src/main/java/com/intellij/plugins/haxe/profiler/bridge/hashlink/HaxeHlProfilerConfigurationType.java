package com.intellij.plugins.haxe.profiler.bridge.hashlink;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.UnnamedConfigurable;
import consulo.localize.LocalizeValue;

/**
 * The "HashLink Profiler" entry of the Run-with-Profiler executor: the VM
 * samples the run itself ({@code hl --profile}). The state carries the
 * sampling rate, editable in the profiler configuration's settings.
 */
@ExtensionImpl
public class HaxeHlProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeHlProfilerConfigurationState> {
  public static final String ID = "HaxeHashLinkProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.hl.configuration.name");
  }

  @Override
  public HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.HASHLINK;
  }

  @Override
  public HaxeHlProfilerConfigurationState getTemplateState() {
    return new HaxeHlProfilerConfigurationState(getDisplayName().get(), HaxeHlProfilerConfigurationState.DEFAULT_SAMPLES_PER_SECOND);
  }

  @Override
  public HaxeHlProfilerConfigurationState copyState(HaxeHlProfilerConfigurationState state) {
    return new HaxeHlProfilerConfigurationState(state.getDisplayName(), state.getSamplesPerSecond());
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeHlProfilerConfigurationState state) {
    return new HaxeHlProfilerConfigurable(state);
  }
}
