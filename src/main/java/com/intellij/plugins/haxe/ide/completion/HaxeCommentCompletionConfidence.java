package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionConfidence;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.util.lang.ThreeState;

import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.inComment;

/** No completion auto-popup in comment. Explicit completion is unaffected. */
public class HaxeCommentCompletionConfidence extends CompletionConfidence {

  @Override
  public ThreeState shouldSkipAutopopup(Editor editor,
                                                 PsiElement contextElement,
                                                 PsiFile psiFile,
                                                 int offset) {
    return inComment.accepts(contextElement) ? ThreeState.YES : ThreeState.UNSURE;
  }
}
