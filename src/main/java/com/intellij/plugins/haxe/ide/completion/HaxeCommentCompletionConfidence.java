package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionConfidence;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.util.lang.ThreeState;

import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.inComment;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/** No completion auto-popup in comment. Explicit completion is unaffected. */
@ExtensionImpl
public class HaxeCommentCompletionConfidence extends CompletionConfidence {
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
    return inComment.accepts(contextElement) ? ThreeState.YES : ThreeState.UNSURE;
  }
}
