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
package com.intellij.plugins.haxe.ide.formatter;

import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.FormattingContext;
import consulo.language.codeStyle.FormattingModel;
import consulo.language.codeStyle.FormattingModelBuilder;
import consulo.language.codeStyle.FormattingModelProvider;
import consulo.language.psi.PsiElement;
import consulo.language.codeStyle.CodeStyleSettings;
import com.intellij.plugins.haxe.metadata.HaxeMetadataLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * @author fedor.korotkov
 */
@ExtensionImpl
public class HaxeFormattingModelBuilder implements FormattingModelBuilder {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeMetadataLanguage.INSTANCE;
  }


  @Override
  public FormattingModel createModel(FormattingContext formattingContext) {
    PsiElement element = formattingContext.getPsiElement();
    CodeStyleSettings settings = formattingContext.getCodeStyleSettings();
    Block rootBlock = new HaxeBlock(element.getNode(), null, null, settings);
    return FormattingModelProvider.createFormattingModelForPsiFile(element.getContainingFile(), rootBlock, settings);
  }
}
