package com.intellij.plugins.haxe.ide.projectStructure.autoimport;

import consulo.externalSystem.model.ProjectSystemId;
import consulo.externalSystem.ui.ExternalSystemIconProvider;
import icons.HaxeIcons;

import consulo.ui.image.Image;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxelibIconProvider implements ExternalSystemIconProvider {
  // Consulo: the system id comes from the extension itself instead of the plugin.xml key
  @Override
  public ProjectSystemId getSystemId() {
    return HaxelibAutoImport.mySystemProjectId.getSystemId();
  }

  @Override
  public Image getReloadIcon() {
    return HaxeIcons.HAXE_RELOAD;
  }
}
