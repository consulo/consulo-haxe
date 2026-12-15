package com.intellij.plugins.haxe.runner.debugger;

import consulo.language.editor.completion.CompletionConfidence;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.util.lang.ThreeState;

/**
 * Keeps completion from auto-popping in the debugger's Set Value editor (a
 * fragment tagged {@link HaxeDebuggerEditorsProvider#LITERAL_VALUE_INPUT}):
 * the expected input is a plain value, and an uninvited lookup steals the
 * Enter that should submit it. Explicit completion (Ctrl+Space) is untouched,
 * as are the evaluate/watches editors.
 */
public class HaxeSetValueCompletionConfidence extends CompletionConfidence {
  @Override
  public ThreeState shouldSkipAutopopup(Editor editor, PsiElement contextElement,
                                        PsiFile psiFile, int offset) {
    return Boolean.TRUE.equals(psiFile.getUserData(HaxeDebuggerEditorsProvider.LITERAL_VALUE_INPUT))
           ? ThreeState.YES : ThreeState.UNSURE;
  }
}
