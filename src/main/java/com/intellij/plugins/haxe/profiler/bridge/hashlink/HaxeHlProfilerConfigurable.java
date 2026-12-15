package com.intellij.plugins.haxe.profiler.bridge.hashlink;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.ui.Component;
import consulo.ui.IntBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.util.FormBuilder;

/** Settings form of one HashLink profiler configuration: the sampling rate. */
// Consulo: unified UI instead of the upstream .form layout
final class HaxeHlProfilerConfigurable extends SimpleConfigurableByProperties {
  private final HaxeHlProfilerConfigurationState state;

  HaxeHlProfilerConfigurable(HaxeHlProfilerConfigurationState state) {
    this.state = state;
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    IntBox samplesBox = IntBox.create(HaxeHlProfilerConfigurationState.DEFAULT_SAMPLES_PER_SECOND).withRange(1, Integer.MAX_VALUE);
    // a cleared entry falls back to the default rather than failing apply
    propertyBuilder.add(samplesBox, state::getSamplesPerSecond,
                        value -> state.setSamplesPerSecond(value == null ? 0 : value));
    return FormBuilder.create()
      .addLabeled(HaxeProfilerBundle.messageValue("haxe.profiler.samples.label"), samplesBox)
      .build();
  }
}
