/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2020 Eric Bishton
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
package com.intellij.plugins.haxe.ide.surroundWith;

import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeBlockStatement;
import com.intellij.plugins.haxe.lang.psi.HaxeDoWhileBody;
import com.intellij.plugins.haxe.lang.psi.HaxeWhileStatement;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeStatementUtils;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;

import java.util.Collections;
import java.util.List;
import consulo.localize.LocalizeValue;

/**
 * @author: Fedor.Korotkov
 */
public class HaxeWhileSurrounder extends HaxeManyStatementsSurrounder {
  @Override
  protected PsiElement doSurroundElements(PsiElement[] elements, PsiElement parent) {
    final HaxeWhileStatement whileStatement =
      (HaxeWhileStatement)HaxeElementGenerator.createStatementFromText(elements[0].getProject(), "while(a) {\n}");
    HaxeDoWhileBody body = whileStatement.getBody();
    HaxeBlockStatement blockStatement = null != body ? body.getBlockStatement() : null;
    addStatements(blockStatement, elements);
    return whileStatement;
  }

  @Override
  protected TextRange getSurroundSelectionRange(PsiElement element) {
    return HaxeStatementUtils.getExpression(element).getTextRange();
  }

  @Override
  public LocalizeValue getTemplateDescription() {
    return HaxeBundle.messageValue("haxe.surrounder.while");
  }
}
