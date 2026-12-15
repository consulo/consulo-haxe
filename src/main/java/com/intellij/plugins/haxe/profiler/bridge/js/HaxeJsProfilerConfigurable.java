package com.intellij.plugins.haxe.profiler.bridge.js;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.ui.Component;
import consulo.ui.IntBox;
import consulo.ui.Label;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;
import consulo.ui.util.FormBuilder;

/** Settings form of one "JavaScript Profiler" configuration: the sampling interval and the note. */
// Consulo: unified UI instead of the upstream .form layout
final class HaxeJsProfilerConfigurable extends SimpleConfigurableByProperties {
  private final HaxeJsProfilerConfigurationState state;

  HaxeJsProfilerConfigurable(HaxeJsProfilerConfigurationState state) {
    this.state = state;
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    IntBox intervalBox = IntBox.create(HaxeJsProfilerConfigurationState.DEFAULT_SAMPLING_INTERVAL_US);
    // the state clamps the interval to V8's accepted range
    propertyBuilder.add(intervalBox, state::getSamplingIntervalUs,
                        value -> state.setSamplingIntervalUs(value == null ? HaxeJsProfilerConfigurationState.DEFAULT_SAMPLING_INTERVAL_US : value));
    return VerticalLayout.create()
      .add(FormBuilder.create()
             .addLabeled(HaxeProfilerBundle.messageValue("haxe.profiler.js.interval.label"), intervalBox)
             .build())
      .add(Label.create(HaxeProfilerBundle.messageValue("haxe.profiler.js.settings.note")));
  }
}
