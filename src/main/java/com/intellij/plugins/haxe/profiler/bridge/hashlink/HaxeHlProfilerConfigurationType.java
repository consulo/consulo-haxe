package com.intellij.plugins.haxe.profiler.bridge.hashlink;

import consulo.configurable.UnnamedConfigurable;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import org.jdom.Element;

/**
 * The "HashLink Profiler" entry of the IU Run-with-Profiler executor: the VM
 * samples the run itself ({@code hl --profile}). The state carries the
 * sampling rate, editable in the profiler configuration's settings.
 */
public class HaxeHlProfilerConfigurationType extends HaxeProfilerConfigurationTypeBase<HaxeHlProfilerConfigurationState> {

  public static final String ID = "HaxeHashLinkProfilerConfiguration";
  private static final String SAMPLES_ATTRIBUTE = "samplesPerSecond";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public String getDisplayName() {
    return HaxeProfilerBundle.message("haxe.profiler.hl.configuration.name");
  }

  @Override
  protected HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.HASHLINK;
  }

  @Override
  protected String stateElementName() {
    return "haxeHashlinkProfiler";
  }

  @Override
  public HaxeHlProfilerConfigurationState getTemplateState() {
    return new HaxeHlProfilerConfigurationState(getDisplayName(), HaxeHlProfilerConfigurationState.DEFAULT_SAMPLES_PER_SECOND);
  }

  @Override
  public HaxeHlProfilerConfigurationState copyState(HaxeHlProfilerConfigurationState state) {
    return new HaxeHlProfilerConfigurationState(state.getDisplayName(), state.getSamplesPerSecond());
  }

  @Override
  protected void readSettings(HaxeHlProfilerConfigurationState state, Element element) {
    state.setSamplesPerSecond(StringUtil.parseInt(element.getAttributeValue(SAMPLES_ATTRIBUTE), state.getSamplesPerSecond()));
  }

  @Override
  protected void writeSettings(HaxeHlProfilerConfigurationState state, Element element) {
    element.setAttribute(SAMPLES_ATTRIBUTE, String.valueOf(state.getSamplesPerSecond()));
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeHlProfilerConfigurationState state) {
    return new HaxeHlProfilerConfigurable(state);
  }
}
