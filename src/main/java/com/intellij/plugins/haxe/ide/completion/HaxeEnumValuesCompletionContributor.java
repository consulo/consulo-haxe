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

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.model.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;

import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.inImportOrUsing;
import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.isSimpleIdentifier;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeEnumValuesCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  public HaxeEnumValuesCompletionContributor() {
    extend(CompletionType.BASIC,
           isSimpleIdentifier.andNot(inImportOrUsing),
           new CompletionProvider() {
             @Override
             public void addCompletions(CompletionParameters parameters,
                                           ProcessingContext context,
                                           CompletionResultSet result) {
               addEnumValuesFromCurrentFile(result, parameters.getOriginalPosition(), parameters.getOriginalFile());
             }
           });
  }

  private static void addEnumValuesFromCurrentFile(CompletionResultSet resultSet, PsiElement contextElement, PsiFile targetFile) {
    if (!(targetFile instanceof HaxeFile)) return;

    final HaxeFileModel fileModel = ((HaxeFile)targetFile).getModel();
    final HaxeClass contextClass = PsiTreeUtil.getStubOrPsiParentOfType(contextElement, HaxeClass.class);
    fileModel.getClassModelsStream()
      .filter(model -> model.haxeClass != contextClass)
      .filter(HaxeClassModel::isEnum)
      .flatMap(model -> ((HaxeEnumModel)model).getValuesStream())
      .forEach(enumValueModel -> {
        LookupElement lookupElement = HaxeLookupElementFactory.create(enumValueModel);
        if (lookupElement != null) resultSet.addElement(lookupElement);
      });
  }
}
