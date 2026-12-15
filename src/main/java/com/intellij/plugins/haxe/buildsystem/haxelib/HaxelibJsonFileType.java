package com.intellij.plugins.haxe.buildsystem.haxelib;

import com.intellij.json.JsonFileType;
import com.intellij.json.JsonLanguage;
import com.intellij.plugins.haxe.HaxeBundle;

import javax.swing.*;
import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;

public class HaxelibJsonFileType extends JsonFileType {

  public static final HaxelibJsonFileType INSTANCE = new HaxelibJsonFileType();
  public static final String DEFAULT_EXTENSION = "json";

  public HaxelibJsonFileType() {
    super(JsonLanguage.INSTANCE);
  }

  // Consulo: FileType#getId is upstream's (non-localized) file type name
  @Override
  public String getId() {
    return "Haxelib.json";
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeBundle.messageValue("haxelib.project.file.description");
  }

  @Override
  public String getDefaultExtension() {
    return DEFAULT_EXTENSION;
  }

  @Override
  public Image getIcon() {
    return icons.HaxeIcons.HAXELIB_JSON;
  }


}
