package com.intellij.plugins.haxe.profiler.bridge.flash;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.configurable.UnnamedConfigurable;
import consulo.disposer.Disposable;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.annotation.RequiredUIAccess;
import org.jspecify.annotations.Nullable;

/** Settings form of one "Flash Profiler" configuration: the telemetry note — the channel has no per-profile options. */
// Consulo: unified UI instead of the upstream .form layout
final class HaxeFlashProfilerConfigurable implements UnnamedConfigurable {

  @RequiredUIAccess
  @Override
  public @Nullable Component createUIComponent(Disposable parentDisposable) {
    return Label.create(HaxeProfilerBundle.messageValue("haxe.profiler.flash.settings.note"));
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
}
