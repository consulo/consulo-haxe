package com.intellij.plugins.haxe.v2.buildsystem;

import icons.HaxeIcons;

import javax.swing.*;
import consulo.ui.image.Image;

/**
 * The kinds of Haxe build/project files shown in the Haxe tool window tree.
 */
public enum HaxeBuildFileType {
  HXML(HaxeIcons.HAXE_LOGO),
  OPENFL(HaxeIcons.OPENFL_LOGO),
  LIME(HaxeIcons.LIME_LOGO),
  NMML(HaxeIcons.NMML_LOGO),
  /** A lime/openfl project script ({@code class X extends HXProject}) - lime targets and actions apply. */
  HXP_PROJECT(HaxeIcons.LIME_LOGO),
  /** A plain hxp build script (arbitrary Haxe run via {@code haxelib run hxp}) - no lime semantics. */
  HXP_SCRIPT(HaxeIcons.HAXE_LOGO);

  private final Image icon;

  HaxeBuildFileType(Image icon) {
    this.icon = icon;
  }

  public Image getIcon() {
    return icon;
  }
}
