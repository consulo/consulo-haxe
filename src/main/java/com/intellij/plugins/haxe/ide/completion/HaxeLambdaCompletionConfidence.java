package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionConfidence;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.util.lang.ThreeState;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * No completion auto-popup while a lambda template's parameter stop is
 * being filled in: the stop has its own lookup of name suggestions, and code
 * completion there would offer the code's symbols, the lambda included, to a
 * user who is typing a name. Explicit completion is unaffected.
 */
@ExtensionImpl
public class HaxeLambdaCompletionConfidence extends CompletionConfidence {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  @Override
  public ThreeState shouldSkipAutopopup(Editor editor,
                                                 PsiElement contextElement,
                                                 PsiFile psiFile,
                                                 int offset) {
    boolean fillingIn = HaxeLambdaLookups.isLambdaTemplateActive(psiFile.getProject(), editor.getDocument());
    return fillingIn ? ThreeState.YES : ThreeState.UNSURE;
  }
}
