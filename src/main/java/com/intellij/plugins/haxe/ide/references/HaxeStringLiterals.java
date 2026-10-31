package com.intellij.plugins.haxe.ide.references;

import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

/** Shared lookups for the string-link feature family. */
final class HaxeStringLiterals {

  private HaxeStringLiterals() {
  }

  /** The string literal whose content the caret sits in, or null. */
  @Nullable
  static HaxeStringLiteralExpression literalAtCaret(PsiFile file, int caretOffset) {
    PsiElement beforeCaret = file.findElementAt(Math.max(caretOffset - 1, 0));
    return PsiTreeUtil.getParentOfType(beforeCaret, HaxeStringLiteralExpression.class, false);
  }

  /** The literal's text from just after the opening quote up to the caret, or null when the caret precedes it. */
  @Nullable
  static String contentBeforeCaret(HaxeStringLiteralExpression literal, PsiFile file, int caretOffset) {
    int contentStart = literal.getTextRange().getStartOffset() + 1;
    if (caretOffset < contentStart) return null;
    return file.getText().substring(contentStart, caretOffset);
  }
}
