package com.intellij.plugins.haxe.v2.buildtools.settings.ui;

import consulo.configurable.ApplicationConfigurable;
import consulo.ui.ex.awtUnsafe.TargetAWT;
import consulo.disposer.Disposable;
import consulo.ui.Component;
import consulo.configurable.SearchableConfigurable;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeFrameworkTargetSettings.Framework;
import org.jspecify.annotations.Nullable;
import javax.swing.JComponent;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

// Consulo: top-level - the component binding generator does not handle nested classes (was HaxeFrameworkConfigurables.*)
abstract class HaxeSettingsGroupPage implements ApplicationConfigurable, SearchableConfigurable {
  private final String id;
  private final String displayName;

  HaxeSettingsGroupPage(String id, String displayName) {
    this.id = id;
    this.displayName = displayName;
  }

  @Override
  public String getId() {
    return id;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return LocalizeValue.of(displayName);
  }

  @Override
  public @Nullable Component createUIComponent(Disposable parentDisposable) {
    return null;
  }

  @Override
  public boolean isModified() {
    return false;
  }

  @Override
  public void apply() {
  }
}
