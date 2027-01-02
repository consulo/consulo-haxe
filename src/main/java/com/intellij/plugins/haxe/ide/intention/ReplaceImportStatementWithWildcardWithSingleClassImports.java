/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017-2017 Ilya Malanin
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
package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeImportStatement;
import com.intellij.plugins.haxe.model.HaxeModel;
import com.intellij.plugins.haxe.model.HaxeModelTarget;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import com.intellij.plugins.haxe.util.HaxeImportUtil;
import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.editor.intention.IntentionExample;
import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Created by as3boyan on 04.10.14.
 */
public class ReplaceImportStatementWithWildcardWithSingleClassImports extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.ReplaceImportStatementWithWildcardWithSingleClassImports";
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue[] getGroupPath() {
    return new LocalizeValue[0];
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeLocalize.intentionReplaceImportStatementWithWildcardWithSingleClassImportsDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionReplaceImportStatementWithWildcardWithSingleClassImportsBefore(),
      HaxeLocalize.intentionReplaceImportStatementWithWildcardWithSingleClassImportsAfter()
    ));
  }

  @Override
  public LocalizeValue getName() {
    return HaxeLocalize.intentionReplaceImportStatementWithWildcardWithSingleClassImportsName();
  }


  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    PsiElement elementAt = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeImportStatement importStatement = PsiTreeUtil.getParentOfType(elementAt, HaxeImportStatement.class);

    return importStatement != null &&
           importStatement.getWildcard() != null &&
           HaxeImportUtil.getExternalReferences(file).stream()
             .anyMatch(element -> HaxeImportUtil.isStatementExposesReference(importStatement, element)) ? getName() : null;
  }

  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();
    PsiElement elementAt = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeImportStatement importStatement = PsiTreeUtil.getParentOfType(elementAt, HaxeImportStatement.class);

    if (importStatement == null || importStatement.getWildcard() == null) return;

    List<PsiElement> newImports = HaxeImportUtil.getExternalReferences(file).stream()
      .map(element -> HaxeImportUtil.exposeReference(importStatement, element))
      .filter(Objects::nonNull)
      .distinct()
      .toList();

    newImports.forEach(elementToImport -> {
      if (elementToImport instanceof HaxeModelTarget) {
        HaxeModel model = ((HaxeModelTarget)elementToImport).getModel();
        HaxeImportStatement newImportStatement =
          HaxeElementGenerator.createImportStatementFromPath(project, model.getQualifiedInfo().getPresentableText());
        if (newImportStatement != null) {
          file.addBefore(newImportStatement, importStatement);
        }
      }
    });

    importStatement.delete();
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }
}
