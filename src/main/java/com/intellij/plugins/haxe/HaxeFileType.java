/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe;

import consulo.language.file.LanguageFileType;
import consulo.virtualFileSystem.VirtualFile;

import javax.swing.*;
import java.nio.charset.StandardCharsets;
import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;

public class HaxeFileType extends LanguageFileType {
  public static final HaxeFileType INSTANCE = new HaxeFileType();

  public static final String DEFAULT_EXTENSION = "hx";

  private HaxeFileType() {
    super(HaxeLanguage.INSTANCE);
  }

  // Consulo: FileType#getId is upstream's (non-localized) file type name
  @Override
  public String getId() {
    return "Haxe";
  }

  public LocalizeValue getDescription() {
    return HaxeBundle.messageValue("haxe.file.type.description");
  }

  public String getDefaultExtension() {
    return DEFAULT_EXTENSION;
  }

  public Image getIcon() {
    return icons.HaxeIcons.HAXE_LOGO;
  }

  @Override
  public String getCharset(VirtualFile file, byte [] content) {
    return StandardCharsets.UTF_8.name();
  }
}
