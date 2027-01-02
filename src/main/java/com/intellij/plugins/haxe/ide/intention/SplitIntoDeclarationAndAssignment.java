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
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.codeStyle.CodeStyleManager;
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

/**
 * Created by as3boyan on 13.11.14.
 */
public class SplitIntoDeclarationAndAssignment extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.SplitIntoDeclarationAndAssignment";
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
    return HaxeLocalize.intentionSplitIntoDeclarationAndAssignmentDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionSplitIntoDeclarationAndAssignmentBefore(),
      HaxeLocalize.intentionSplitIntoDeclarationAndAssignmentAfter()
    ));
  }

  @Override
  public LocalizeValue getName() {
    return HaxeLocalize.intentionSplitIntoDeclarationAndAssignmentName();
  }


  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    PsiElement elementAt = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeLocalVarDeclaration localVarDeclaration = PsiTreeUtil.getParentOfType(elementAt, HaxeLocalVarDeclaration.class);
    if (localVarDeclaration != null) {
      HaxeVarInit varInit = localVarDeclaration.getVarInit();
      return varInit != null ? getName() : null;
    }
    return null;
  }

  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();
    PsiElement elementAt = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeLocalVarDeclarationList localVarDeclarationList = PsiTreeUtil.getParentOfType(elementAt, HaxeLocalVarDeclarationList.class);

    if (localVarDeclarationList == null) return;
    List<HaxeLocalVarDeclaration> list = localVarDeclarationList.getLocalVarDeclarationList();
    if (list.size() != 1) return;
    HaxeLocalVarDeclaration declaration = list.get(0);
    String name = declaration.getComponentName().getName();
    HaxeTypeTag typeTag = declaration.getTypeTag();
    HaxeVarInit varInit = declaration.getVarInit();

    String text = "var " + name;
    if (typeTag != null) {
      text += " " + typeTag.getText();
    }
    text += ";";
    HaxeFieldDeclaration varDeclaration = HaxeElementGenerator.createVarDeclaration(project, text);
    text = name + varInit.getText();

    varDeclaration.getNode().addLeaf(HaxeTokenTypes.OSEMI, "\n", null);
    PsiElement statementFromText = HaxeElementGenerator.createStatementFromText(project, text);
    statementFromText.getNode().addLeaf(HaxeTokenTypes.OSEMI, ";", null);

    localVarDeclarationList.getParent().addBefore(varDeclaration, localVarDeclarationList);
    PsiElement replace = localVarDeclarationList.replace(statementFromText);

    final TextRange range = replace.getTextRange();
    final PsiFile baseFile = file.getViewProvider().getPsi(file.getViewProvider().getBaseLanguage());
    CodeStyleManager.getInstance(project).reformatText(baseFile, range.getStartOffset(), range.getEndOffset());
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }
}
