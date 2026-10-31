package com.intellij.plugins.haxe.ide.projectStructure.autoimport;

import com.intellij.openapi.externalSystem.ui.ExternalSystemIconProvider;
import icons.HaxeIcons;

import javax.swing.*;

public class HaxelibIconProvider implements ExternalSystemIconProvider {
  @Override
  public Icon getReloadIcon() {
    return HaxeIcons.HAXE_RELOAD;
  }
}
