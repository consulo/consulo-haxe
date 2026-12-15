package com.intellij.plugins.haxe.profiler.bridge.tracy;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerConfigurationTypeBase;
import com.intellij.plugins.haxe.profiler.tracy.wire.TracyProtocolVersion;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.UnnamedConfigurable;
import consulo.localize.LocalizeValue;

/**
 * The "hxcpp Tracy" entry of the Run-with-Profiler executor: builds the
 * program with hxcpp's Tracy client compiled in ({@code -D HXCPP_TRACY},
 * exact instrumented zones for every haxe function), captures the stream
 * with the pure-Java receiver and saves it as a session file. Needs an
 * hxcpp version that bundles Tracy (haxe 5 era).
 * <p>
 * Consulo: the platform persists the state as a bean (memory capture on,
 * process CPU off and protocol detection by default, from the state's own
 * initial values).
 */
@ExtensionImpl
public class HaxeHxcppTracyProfilerConfigurationType
  extends HaxeProfilerConfigurationTypeBase<HaxeHxcppTracyProfilerConfigurationState> {
  public static final String ID = "HaxeHxcppTracyProfilerConfiguration";

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.hxcpp.tracy.configuration.name");
  }

  /** The user-visible name of a protocol version ("76 (Tracy 0.13)"), for the settings dropdown and the capture notification. */
  static String protocolLabel(TracyProtocolVersion version) {
    return HaxeProfilerBundle.message("haxe.profiler.tracy.protocol.version", version.wire(), version.tracyRelease());
  }

  @Override
  public HaxeProfilableRunConfiguration.Lane lane() {
    return HaxeProfilableRunConfiguration.Lane.HXCPP;
  }

  @Override
  public HaxeHxcppTracyProfilerConfigurationState getTemplateState() {
    return new HaxeHxcppTracyProfilerConfigurationState(getDisplayName().get());
  }

  @Override
  public HaxeHxcppTracyProfilerConfigurationState copyState(HaxeHxcppTracyProfilerConfigurationState state) {
    HaxeHxcppTracyProfilerConfigurationState copy = new HaxeHxcppTracyProfilerConfigurationState(state.getDisplayName());
    copy.setCompressionLevel(state.getCompressionLevel());
    copy.setCaptureMemory(state.isCaptureMemory());
    copy.setCollectProcessCpu(state.isCollectProcessCpu());
    copy.setPinnedProtocol(state.getPinnedProtocol());
    return copy;
  }

  @Override
  public UnnamedConfigurable createConfigurable(HaxeHxcppTracyProfilerConfigurationState state) {
    return new HaxeHxcppTracyProfilerConfigurable(state);
  }
}
