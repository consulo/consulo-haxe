package com.intellij.plugins.haxe.ide.projectStructure.autoimport;

import consulo.externalSystem.ui.ExternalSystemIconProvider;
import icons.HaxeIcons;

import javax.swing.*;
import consulo.ui.image.Image;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxelibIconProvider implements ExternalSystemIconProvider {
  @Override
  public Image getReloadIcon() {
    return HaxeIcons.HAXE_RELOAD;
  }
}
