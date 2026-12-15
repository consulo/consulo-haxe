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
package com.intellij.plugins.haxe.buildsystem.nmml;

import consulo.xml.language.XmlLikeFileType;
import consulo.xml.language.XMLLanguage;
import com.intellij.plugins.haxe.HaxeBundle;

import javax.swing.*;
import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;

/**
 * @author: Fedor.Korotkov
 */
public class NMMLFileType extends XmlLikeFileType {
  public static final NMMLFileType INSTANCE = new NMMLFileType();
  public static final String DEFAULT_EXTENSION = "nmml";

  public NMMLFileType() {
    super(XMLLanguage.INSTANCE);
  }

  // Consulo: FileType#getId is upstream's (non-localized) file type name
  @Override
  public String getId() {
    return "NMML";
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeBundle.messageValue("nme.nmml.description");
  }

  @Override
  public String getDefaultExtension() {
    return DEFAULT_EXTENSION;
  }

  @Override
  public Image getIcon() {
    return icons.HaxeIcons.NMML_LOGO;
  }
}
