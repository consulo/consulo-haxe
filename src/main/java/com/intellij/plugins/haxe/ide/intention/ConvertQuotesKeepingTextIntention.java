package com.intellij.plugins.haxe.ide.intention;

import consulo.language.editor.intention.BaseIntentionAction;
import consulo.language.editor.intention.preview.IntentionPreviewInfo;
import consulo.language.editor.WriteCommandAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import com.intellij.plugins.haxe.model.fixer.HaxeSurroundFixer;
import consulo.language.psi.PsiFile;
import consulo.language.util.IncorrectOperationException;
import consulo.localize.LocalizeValue;

/**
 * The second choice on a double-quoted string holding a {@code $}: single quotes
 * with every {@code $} escaped, so the text stays what it was. The plain
 * {@link ConvertQuotesIntention} on the same string starts interpolating instead.
 */
public class ConvertQuotesKeepingTextIntention extends BaseIntentionAction {


  public String getFamilyName() {
    return HaxeBundle.message("haxe.intention.convert.quotes.family");
  }

  @Override
  public LocalizeValue getText() {
    return HaxeBundle.messageValue("haxe.quickfix.convert.to.single.quotes.keep.text");
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    HaxeStringLiteralExpression expression = ConvertQuotesIntention.stringLiteralAt(editor, file);
    return expression != null
           && ConvertQuotesIntention.isWrappedWithDoubleQuotes(expression)
           && ConvertQuotesIntention.hasDollar(expression);
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    HaxeStringLiteralExpression expression = ConvertQuotesIntention.stringLiteralAt(editor, file);
    if (expression == null) return;
    String commandName = HaxeBundle.message("haxe.intention.convert.quotes.command");
    WriteCommandAction.runWriteCommandAction(project, commandName, null, HaxeSurroundFixer.replaceQuotesWithSingleQuotesKeepingText(expression));
  }

  @Override
  public IntentionPreviewInfo generatePreview(Project project, Editor editor, PsiFile psiFile) {
    HaxeStringLiteralExpression expression = ConvertQuotesIntention.stringLiteralAt(editor, psiFile);
    if (expression == null) return IntentionPreviewInfo.EMPTY;
    HaxeSurroundFixer.replaceQuotesWithSingleQuotesKeepingText(expression).run();
    return IntentionPreviewInfo.DIFF;
  }
}
