package com.intellij.plugins.haxe.profiler.bridge.hxcpp;

import consulo.configurable.UnnamedConfigurable;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import consulo.ui.ex.awt.JBLabel;
import org.jspecify.annotations.Nullable;

import javax.swing.JComponent;

/**
 * The "hxcpp Profiler" entry of the IU Run-with-Profiler executor: builds the
 * program with hxcpp's built-in sampler compiled in (an injected bootstrap
 * starts and stops it around main). No settings: the sampler ticks at a
 * fixed 1 ms.
 */
public class HaxeHxcppProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeHxcppProfilerConfigurationState> {

  public static final String ID = "HaxeHxcppProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getDisplayName() {
    return HaxeProfilerBundle.message("haxe.profiler.hxcpp.configuration.name");
  }

  @Override
  protected HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.HXCPP;
  }

  @Override
  protected String stateElementName() {
    return "haxeHxcppProfiler";
  }

  @Override
  public HaxeHxcppProfilerConfigurationState getTemplateState() {
    return new HaxeHxcppProfilerConfigurationState(getDisplayName());
  }

  @Override
  public HaxeHxcppProfilerConfigurationState copyState(HaxeHxcppProfilerConfigurationState state) {
    return new HaxeHxcppProfilerConfigurationState(state.getDisplayName());
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeHxcppProfilerConfigurationState state) {
    return new UnnamedConfigurable() {
      @Override
      public @Nullable JComponent createComponent() {
        return new JBLabel(HaxeProfilerBundle.message("haxe.profiler.hxcpp.settings.fixed.rate"));
      }

      @Override
      public boolean isModified() {
        return false;
      }

      @Override
      public void apply() {
      }
    };
  }
}
