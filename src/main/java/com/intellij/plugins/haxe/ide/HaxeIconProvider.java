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
package com.intellij.plugins.haxe.ide;

import consulo.component.util.Iconable;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponent;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.util.List;
import consulo.ui.image.Image;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.icon.IconDescriptorUpdater;
import consulo.language.icon.IconDescriptor;
import consulo.language.icon.IconDescriptorUpdaters;
import consulo.annotation.access.RequiredReadAction;
import com.intellij.plugins.haxe.HaxeComponentType;

/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
/**
 * Consulo: IconProvider is an {@link IconDescriptorUpdater}; component icons (upstream's PsiElement#getIcon overrides)
 * come from {@link HaxeComponentType} here as well.
 */
public class HaxeIconProvider implements IconDescriptorUpdater {
  @RequiredReadAction
  @Override
  public void updateIcon(IconDescriptor iconDescriptor, PsiElement element, int flags) {
    Image icon = getIcon(element, flags);
    if (icon != null) {
      iconDescriptor.setMainIcon(icon);
    }
  }

  @Nullable
  @RequiredReadAction
  public Image getIcon(PsiElement element, @Iconable.IconFlags int flags) {
    if (element instanceof HaxeFile) {
      return getHaxeFileIcon((HaxeFile)element, flags);
    }
    // TODO: a dedicated hxformat.json icon (it shares haxelib.json's)
    if (element instanceof PsiFile file && HaxeToolConfigs.FORMATTER_CONFIG_NAME.equals(file.getName())) {
      return HaxeIcons.HAXELIB_JSON;
    }
    HaxeComponentType componentType = HaxeComponentType.typeOf(element);
    return componentType != null ? componentType.getIcon() : null;
  }

  @Nullable
  private static Image getHaxeFileIcon(HaxeFile file, @Iconable.IconFlags int flags) {
    final String fileName = FileUtil.getNameWithoutExtension(file.getName());
    List<HaxeClass> declarations = HaxeResolveUtil.findComponentDeclarations(file);
    for (HaxeComponent component : declarations) {
      if (fileName.equals(component.getName())) {
        return IconDescriptorUpdaters.getIcon(component, flags);
      }
    }
    if (!declarations.isEmpty()) {
      return HaxeIcons.Module;
    }
    return null;
  }
}
