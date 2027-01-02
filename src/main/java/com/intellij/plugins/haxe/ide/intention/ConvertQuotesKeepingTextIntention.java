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
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The second choice on a double-quoted string holding a {@code $}: single quotes
 * with every {@code $} escaped, so the text stays what it was. The plain
 * {@link ConvertQuotesIntention} on the same string starts interpolating instead.
 */
public class ConvertQuotesKeepingTextIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.ConvertQuotesKeepingTextIntention";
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
    return HaxeLocalize.intentionConvertQuotesKeepingTextDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionConvertQuotesKeepingTextBefore(),
      HaxeLocalize.intentionConvertQuotesKeepingTextAfter()
    ));
  }

  public String getFamilyName() {
    return HaxeBundle.message("haxe.intention.convert.quotes.family");
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.convert.to.single.quotes.keep.text");
  }

  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeStringLiteralExpression expression = ConvertQuotesIntention.stringLiteralAt(editor, file);
    return expression != null
           && ConvertQuotesIntention.isWrappedWithDoubleQuotes(expression)
           && ConvertQuotesIntention.hasDollar(expression) ? getName() : null;
  }

  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeStringLiteralExpression expression = ConvertQuotesIntention.stringLiteralAt(editor, file);
    if (expression == null) return;
    String commandName = HaxeBundle.message("haxe.intention.convert.quotes.command");
    WriteCommandAction.runWriteCommandAction(project, commandName, null, HaxeSurroundFixer.replaceQuotesWithSingleQuotesKeepingText(expression));
  }

  @Override
  protected IntentionPreviewInfo generatePreview(IntentionContext previewContext) {
    HaxeStringLiteralExpression expression = ConvertQuotesIntention.stringLiteralAt(previewContext.editor(), previewContext.file());
    if (expression == null) return IntentionPreviewInfo.EMPTY;
    HaxeSurroundFixer.replaceQuotesWithSingleQuotesKeepingText(expression).run();
    return IntentionPreviewInfo.DIFF;
  }
}
