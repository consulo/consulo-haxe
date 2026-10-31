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
package com.intellij.plugins.haxe.ide.highlight;

import consulo.colorScheme.TextAttributesKey;
import consulo.language.editor.highlight.SyntaxHighlighter;
import consulo.colorScheme.setting.AttributesDescriptor;
import consulo.colorScheme.setting.ColorDescriptor;
import consulo.language.editor.colorScheme.setting.ColorSettingsPage;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.util.Map;
import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HXMLColorSettingsPage implements ColorSettingsPage {
  private static final AttributesDescriptor[] DESCRIPTORS = new AttributesDescriptor[]{
    new AttributesDescriptor("Key", HXMLSyntaxHighlighter.KEY),
    new AttributesDescriptor("Value", HXMLSyntaxHighlighter.VALUE),
    new AttributesDescriptor("Comment", HXMLSyntaxHighlighter.COMMENT),
    new AttributesDescriptor("Include", HXMLSyntaxHighlighter.INCLUDE),
    new AttributesDescriptor("ClassName", HXMLSyntaxHighlighter.CLASS_NAME),
  };

  @Nullable
  @Override
  public Image getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public SyntaxHighlighter getHighlighter() {
    return new HXMLSyntaxHighlighter();
  }

  @Override
  public String getDemoText() {
    return "build-each2.hxml\n" +
           "\n" +
           "-main test.Test\n" +
           "--each\n" +
           "\n" +
           "-neko bin/Test.n\n" +
           "-cmd neko bin/Test.n\n" +
           "\n" +
           "# --next\n" +
           "# -swf bin/Test.swf\n" +
           "# -cmd open bin/Test.swf\n" +
           "\n" +
           "test.pack.ForceImportMe2016\n";
  }

  @Nullable
  @Override
  public Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
    return null;
  }

  @Override
  public AttributesDescriptor[] getAttributeDescriptors() {
    return DESCRIPTORS;
  }

  @Override
  public ColorDescriptor[] getColorDescriptors() {
    return ColorDescriptor.EMPTY_ARRAY;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return LocalizeValue.of("HXML");
  }
}
