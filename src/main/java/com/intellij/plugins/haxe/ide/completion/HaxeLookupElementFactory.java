/*
 * Copyright 2018 Ilya Malanin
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
package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.navigation.ItemPresentation;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import com.intellij.plugins.haxe.model.HaxeExposableModel;
import com.intellij.plugins.haxe.model.HaxeModel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.ui.image.Image;

public class HaxeLookupElementFactory {
  public static LookupElementBuilder create(HaxeModel model) {
    return create(model, null, true);
  }

  @Nullable
  public static LookupElementBuilder create(HaxeModel model, @Nullable String alias) {
    return create(model, alias, true);
  }
  public static LookupElementBuilder create(HaxeModel model, @Nullable String alias, boolean showAliasText) {
    PsiElement basePsi = model.getBasePsi();
    ItemPresentation presentation = null;
    if(basePsi instanceof HaxeModule haxeModule) {
      presentation = haxeModule.getPresentation();
    }else {
      HaxeNamedComponent namedComponent = getNamedComponent(basePsi);
      if (namedComponent != null) {
        presentation = namedComponent.getPresentation();
      }
    }


    if(presentation == null) return null;

    String name = StringUtil.defaultIfEmpty(alias, model.getName());
    String presentableText = null;
    String tailText = getParentPath(model);
    Image icon = null;


    if (presentation != null) {
      icon = presentation.getIcon(false);
      presentableText = presentation.getPresentableText().get();
    }

    LookupElementBuilder lookupElement = LookupElementBuilder.create(basePsi, name);

    if (presentableText != null) {
      if (alias != null && presentableText.startsWith(model.getName())) {
        presentableText = presentableText.replace(model.getName(), alias);
      }
      lookupElement = lookupElement.withPresentableText(presentableText);
    }

    if (icon != null) lookupElement = lookupElement.withIcon(icon);

    if (tailText != null) {
      if (alias != null && showAliasText) {
        tailText = HaxeBundle.message("haxe.lookup.alias", tailText + "." + model.getName());
      }
      tailText = " " + tailText;
      lookupElement = lookupElement.withTailText(tailText, true);
    }

    return lookupElement;
  }

  public static LookupElementBuilder create(HaxeNamedComponent namedComponent, @Nullable String alias) {

    String name = StringUtil.defaultIfEmpty(alias, namedComponent.getName());
    String presentableText = null;
    Image icon = null;

    ItemPresentation presentation = namedComponent.getPresentation();
    if (presentation != null) {
      icon = presentation.getIcon(false);
      presentableText = presentation.getPresentableText().get();
    }

    LookupElementBuilder lookupElement = LookupElementBuilder.create(namedComponent, name);

    if (presentableText != null) {
      if (alias != null) {
        presentableText = alias;
      }
      lookupElement = lookupElement.withPresentableText(presentableText);
    }

    if (icon != null) lookupElement = lookupElement.withIcon(icon);

    return lookupElement;
  }

  @Nullable
  private static HaxeNamedComponent getNamedComponent(PsiElement element) {
    return element instanceof HaxeNamedComponent namedComponent
           ? namedComponent
           : PsiTreeUtil.findChildOfType(element, HaxeNamedComponent.class);
  }

  @Nullable
  private static String getParentPath(HaxeModel model) {
    final HaxeExposableModel parent = model.getExhibitor();
    if (parent != null) {
      final FullyQualifiedInfo qualifiedInfo = parent.getQualifiedInfo();
      if (qualifiedInfo != null) {
        return qualifiedInfo.getPresentableText();
      }
    }

    return null;
  }
}
