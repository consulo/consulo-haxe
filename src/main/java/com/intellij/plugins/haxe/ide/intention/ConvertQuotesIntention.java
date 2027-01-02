/*
 * Copyright 2017-2017 Ilya Malanin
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
package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import com.intellij.plugins.haxe.model.fixer.HaxeSurroundFixer;
import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.editor.intention.IntentionExample;
import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.editor.intention.preview.IntentionPreviewInfo;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Switches a string literal between single and double quotes. One instance
 * serves every editor, so nothing about the caret's literal is kept between
 * the calls: {@link #isAvailable} sets the label for the literal it found and
 * {@link #invoke} finds the literal again.
 */
public class ConvertQuotesIntention extends SingleFixIntentionTool {
  private static final String DOUBLE_QUOTES = "\"";

  @Override
  public String getId() {
    return "haxe.ConvertQuotesIntention";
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
    return HaxeLocalize.intentionConvertQuotesDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionConvertQuotesBefore(),
      HaxeLocalize.intentionConvertQuotesAfter()
    ));
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.intention.convert.quotes.family");
  }


  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeStringLiteralExpression expression = stringLiteralAt(editor, file);
    if (expression == null) return null;
    return labelFor(expression);
  }

  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeStringLiteralExpression expression = stringLiteralAt(editor, file);
    if (expression == null) return;
    String commandName = HaxeBundle.message("haxe.intention.convert.quotes.command");
    WriteCommandAction.runWriteCommandAction(project, commandName, null, HaxeSurroundFixer.exchangeQuoteType(expression));
  }

  @Override
  protected IntentionPreviewInfo generatePreview(IntentionContext previewContext) {
    HaxeStringLiteralExpression expression = stringLiteralAt(previewContext.editor(), previewContext.file());
    if (expression == null) return IntentionPreviewInfo.EMPTY;
    HaxeSurroundFixer.exchangeQuoteType(expression).run();
    return IntentionPreviewInfo.DIFF;
  }

  /** The label says what the switch does to a {@code $}: the two quote kinds differ in exactly that. */
  private static LocalizeValue labelFor(HaxeStringLiteralExpression expression) {
    if (isWrappedWithDoubleQuotes(expression)) {
      return hasDollar(expression)
             ? HaxeBundle.messageValue("haxe.quickfix.convert.to.single.quotes.interpolating")
             : HaxeBundle.messageValue("haxe.quickfix.surround.with.single.quotation.marks");
    }
    return hasInterpolation(expression)
           ? HaxeBundle.messageValue("haxe.quickfix.convert.to.double.quotes.plain.text")
           : HaxeBundle.messageValue("haxe.quickfix.surround.with.double.quotation.marks");
  }

  /** The string literal at the caret of a Haxe file, or null. */
  @Nullable
  static HaxeStringLiteralExpression stringLiteralAt(Editor editor, PsiFile file) {
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
    return PsiTreeUtil.getParentOfType(place, HaxeStringLiteralExpression.class);
  }

  /** Whether a single-quoted string interpolates something; only the lexer of single quotes produces template entries. */
  static boolean hasInterpolation(HaxeStringLiteralExpression expression) {
    return !expression.getLongTemplateEntryList().isEmpty() || !expression.getShortTemplateEntryList().isEmpty();
  }

  /** Whether a double-quoted string holds a {@code $} that single quotes would start interpolating. */
  static boolean hasDollar(HaxeStringLiteralExpression expression) {
    return expression.getText().indexOf('$') >= 0;
  }

  static boolean isWrappedWithDoubleQuotes(HaxeStringLiteralExpression expression) {
    PsiElement opening = expression.getFirstChild();
    return opening != null && opening.textMatches(DOUBLE_QUOTES);
  }
}