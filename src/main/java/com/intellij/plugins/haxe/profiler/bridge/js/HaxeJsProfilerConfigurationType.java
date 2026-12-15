package com.intellij.plugins.haxe.profiler.bridge.js;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.UnnamedConfigurable;
import consulo.localize.LocalizeValue;

/**
 * The "JavaScript Profiler" entry of the Run-with-Profiler executor: a
 * browser launch with a Chromium the IDE started itself (DevTools port
 * open), V8's sampling profiler driven over CDP in one-second stop/start
 * segments streamed into the session file. A browser closed by hand keeps
 * what was collected. Chromium-family only: Firefox speaks no CDP.
 */
@ExtensionImpl
public class HaxeJsProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeJsProfilerConfigurationState> {
  public static final String ID = "HaxeJsProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.js.configuration.name");
  }

  @Override
  public HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.JS;
  }

  @Override
  public HaxeJsProfilerConfigurationState getTemplateState() {
    return new HaxeJsProfilerConfigurationState(getDisplayName().get());
  }

  @Override
  public HaxeJsProfilerConfigurationState copyState(HaxeJsProfilerConfigurationState state) {
    HaxeJsProfilerConfigurationState copy = new HaxeJsProfilerConfigurationState(state.getDisplayName());
    copy.setSamplingIntervalUs(state.getSamplingIntervalUs());
    return copy;
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeJsProfilerConfigurationState state) {
    return new HaxeJsProfilerConfigurable(state);
  }
}
