package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionConfidence;
import consulo.document.Document;
import consulo.language.psi.PsiDocumentManager;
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
  public ThreeState shouldSkipAutopopup(PsiElement contextElement,
                                                 PsiFile psiFile,
                                                 int offset) {
    // Consulo: no editor is passed in; use the file's document
    Document document = PsiDocumentManager.getInstance(psiFile.getProject()).getDocument(psiFile);
    if (document == null) return ThreeState.UNSURE;
    boolean fillingIn = HaxeLambdaLookups.isLambdaTemplateActive(psiFile.getProject(), document);
    return fillingIn ? ThreeState.YES : ThreeState.UNSURE;
  }
}
