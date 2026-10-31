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

import consulo.language.editor.intention.IntentionAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;

import java.util.List;

/**
 * Created by as3boyan on 13.11.14.
 */
public class SplitIntoDeclarationAndAssignment implements IntentionAction {
  @Override
  public String getText() {
    return "Split into declaration and assignment";
  }

  @Override
  public String getFamilyName() {
    return getText();
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    PsiElement elementAt = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeLocalVarDeclaration localVarDeclaration = PsiTreeUtil.getParentOfType(elementAt, HaxeLocalVarDeclaration.class);
    if (localVarDeclaration != null) {
      HaxeVarInit varInit = localVarDeclaration.getVarInit();
      return varInit != null;
    }
    return false;
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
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
