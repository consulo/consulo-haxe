package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.intention.IntentionAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.document.Document;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;
import consulo.localize.LocalizeValue;

/**
 * Replaces a range a compiler diagnostic points at with new text, or removes
 * it when the replacement is empty. Backs the unused-import and
 * removable-code fixes (haxe 5 may supply {@code newCode}) and the spelling
 * corrections. Diagnostics are a background snapshot, so the fix first
 * checks that the document still holds the captured text at the captured
 * offsets, and does nothing when the code moved. A line left blank by a
 * removal is removed whole.
 *
 * Implements both fix interfaces, because Inspect Code keeps an annotation's
 * fix only when it is a {@link LocalQuickFix}. The document comes from the
 * file, never the editor, since the batch path has no editor.
 */
final class HaxeReplaceRangeQuickFix implements IntentionAction, LocalQuickFix {
  private final String text;
  private final TextRange range;
  private final String expectedText;
  private final String replacement;

  HaxeReplaceRangeQuickFix(String text, TextRange range,
                           String expectedText, String replacement) {
    this.text = text;
    this.range = range;
    this.expectedText = expectedText;
    this.replacement = replacement;
  }

  @Override
  public LocalizeValue getText() {
    return LocalizeValue.of(text);
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of(text);
  }


  public String getFamilyName() {
    return HaxeBundle.message("haxe.diagnostics.fix.family");
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    Document document = documentOf(file);
    return document != null && rangeStillMatches(document);
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    Document document = documentOf(file);
    if (document != null) {
      applyTo(document);
    }
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement element = descriptor.getPsiElement();
    PsiFile file = element == null ? null : element.getContainingFile();
    Document document = file == null ? null : documentOf(file);
    if (document != null) {
      applyTo(document);
    }
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }

  private void applyTo(Document document) {
    if (!rangeStillMatches(document)) return;

    if (replacement.isEmpty()) {
      TextRange toDelete = widenToBlankedLines(document, range);
      document.deleteString(toDelete.getStartOffset(), toDelete.getEndOffset());
    }
    else {
      document.replaceString(range.getStartOffset(), range.getEndOffset(), replacement);
    }
  }

  @Nullable
  private static Document documentOf(PsiFile file) {
    return file.getViewProvider().getDocument();
  }

  private boolean rangeStillMatches(Document document) {
    if (range.getEndOffset() > document.getTextLength()) return false;
    return expectedText.equals(document.getText(range));
  }

  /** When the deletion leaves only whitespace on its line(s), take the whole lines including the break. */
  private static TextRange widenToBlankedLines(Document document, TextRange range) {
    int startLine = document.getLineNumber(range.getStartOffset());
    int endLine = document.getLineNumber(range.getEndOffset());
    int lineStart = document.getLineStartOffset(startLine);
    int lineEnd = document.getLineEndOffset(endLine);

    String before = document.getText(new TextRange(lineStart, range.getStartOffset()));
    String after = document.getText(new TextRange(range.getEndOffset(), lineEnd));
    if (!before.isBlank() || !after.isBlank()) return range;

    int withSeparator = endLine + 1 < document.getLineCount()
                        ? document.getLineStartOffset(endLine + 1)
                        : lineEnd;
    return new TextRange(lineStart, withSeparator);
  }
}
