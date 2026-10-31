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
@ExtensionImpl
public final class HaxeLimeTargetsConfigurable extends HaxeFrameworkTargetsConfigurable {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public String getId() {
    return "settings.haxe.frameworks.lime";
  }

  @Override
  public String getParentId() {
    return "settings.haxe.frameworks";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.frameworks.targets.lime");
  }

  public HaxeLimeTargetsConfigurable() {
    super(Framework.LIME, "settings.haxe.frameworks.lime", HaxeBundle.message("haxe.frameworks.targets.lime"));
  }
}
