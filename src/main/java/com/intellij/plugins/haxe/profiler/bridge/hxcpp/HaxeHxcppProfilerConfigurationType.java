package com.intellij.plugins.haxe.profiler.bridge.hxcpp;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.UnnamedConfigurable;
import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.annotation.RequiredUIAccess;
import org.jspecify.annotations.Nullable;

/**
 * The "hxcpp Profiler" entry of the Run-with-Profiler executor: builds the
 * program with hxcpp's built-in sampler compiled in (an injected bootstrap
 * starts and stops it around main). No settings: the sampler ticks at a
 * fixed 1 ms.
 */
@ExtensionImpl
public class HaxeHxcppProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeHxcppProfilerConfigurationState> {
  public static final String ID = "HaxeHxcppProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.hxcpp.configuration.name");
  }

  @Override
  public HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.HXCPP;
  }

  @Override
  public HaxeHxcppProfilerConfigurationState getTemplateState() {
    return new HaxeHxcppProfilerConfigurationState(getDisplayName().get());
  }

  @Override
  public HaxeHxcppProfilerConfigurationState copyState(HaxeHxcppProfilerConfigurationState state) {
    return new HaxeHxcppProfilerConfigurationState(state.getDisplayName());
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeHxcppProfilerConfigurationState state) {
    return new UnnamedConfigurable() {
      @RequiredUIAccess
      @Override
      public @Nullable Component createUIComponent(Disposable parentDisposable) {
        return Label.create(HaxeProfilerBundle.messageValue("haxe.profiler.hxcpp.settings.fixed.rate"));
      }

      @RequiredUIAccess
      @Override
      public boolean isModified() {
        return false;
      }

      @RequiredUIAccess
      @Override
      public void apply() {
      }
    };
  }
}
