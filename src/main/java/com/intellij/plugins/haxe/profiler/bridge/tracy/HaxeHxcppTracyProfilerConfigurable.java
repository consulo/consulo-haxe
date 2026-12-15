package com.intellij.plugins.haxe.profiler.bridge.tracy;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.tracy.wire.TracyProtocolVersion;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.ui.CheckBox;
import consulo.ui.ComboBox;
import consulo.ui.Component;
import consulo.ui.IntBox;
import consulo.ui.Label;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;
import consulo.ui.style.ComponentColors;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Settings form of one "hxcpp Tracy" configuration: compression level, the feature toggles and the protocol choice. */
// Consulo: unified UI instead of the upstream .form layout
final class HaxeHxcppTracyProfilerConfigurable extends SimpleConfigurableByProperties {

  /** One protocol dropdown entry: a version, or null for detection. */
  private record ProtocolChoice(@Nullable TracyProtocolVersion version) {
    String label() {
      if (version == null) return HaxeProfilerBundle.message("haxe.profiler.tracy.protocol.auto");
      return HaxeHxcppTracyProfilerConfigurationType.protocolLabel(version);
    }
  }

  private final HaxeHxcppTracyProfilerConfigurationState state;

  HaxeHxcppTracyProfilerConfigurable(HaxeHxcppTracyProfilerConfigurationState state) {
    this.state = state;
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    IntBox levelBox = IntBox.create(HaxeHxcppTracyProfilerConfigurationState.DEFAULT_COMPRESSION_LEVEL).withRange(0, 9);
    propertyBuilder.add(levelBox, state::getCompressionLevel,
                        value -> state.setCompressionLevel(value == null ? HaxeHxcppTracyProfilerConfigurationState.DEFAULT_COMPRESSION_LEVEL : value));

    CheckBox captureMemoryBox = CheckBox.create(HaxeProfilerBundle.messageValue("haxe.profiler.tracy.capture.memory"));
    propertyBuilder.add(captureMemoryBox, state::isCaptureMemory, state::setCaptureMemory);

    CheckBox collectProcessCpuBox = CheckBox.create(HaxeProfilerBundle.messageValue("haxe.profiler.tracy.collect.process.cpu"));
    propertyBuilder.add(collectProcessCpuBox, state::isCollectProcessCpu, state::setCollectProcessCpu);

    List<ProtocolChoice> choices = new ArrayList<>();
    choices.add(new ProtocolChoice(null));
    for (TracyProtocolVersion version : TracyProtocolVersion.values()) {
      choices.add(new ProtocolChoice(version));
    }
    ComboBox<ProtocolChoice> protocolBox = ComboBox.create(choices);
    protocolBox.setTextRenderer(choice -> choice == null ? LocalizeValue.empty() : LocalizeValue.of(choice.label()));
    propertyBuilder.add(protocolBox, () -> new ProtocolChoice(state.getPinnedProtocol()),
                        choice -> state.setPinnedProtocol(choice == null ? null : choice.version()));

    return VerticalLayout.create()
      .add(FormBuilder.create()
             .addLabeled(HaxeProfilerBundle.messageValue("haxe.profiler.compression.label"), levelBox)
             .build())
      .add(note("haxe.profiler.compression.note"))
      .add(captureMemoryBox)
      .add(note("haxe.profiler.tracy.capture.memory.note"))
      .add(collectProcessCpuBox)
      .add(FormBuilder.create()
             .addLabeled(HaxeProfilerBundle.messageValue("haxe.profiler.tracy.protocol.label"), protocolBox)
             .build())
      .add(note("haxe.profiler.tracy.protocol.note"))
      .add(note("haxe.profiler.hxcpp.tracy.settings.note"));
  }

  @RequiredUIAccess
  private static Label note(String key) {
    Label label = Label.create(HaxeProfilerBundle.messageValue(key));
    label.setForegroundColor(ComponentColors.DISABLED_TEXT);
    return label;
  }
}
