package com.intellij.plugins.haxe.ide.injection;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * No completion runs inside a doc comment's injected code fences - they are
 * highlight-only (item insertion through the fragment's DocumentWindow is
 * not supported). Inactive conditional branches are NOT blocked: their
 * parsed PSI takes best-effort completion under the current defines - the
 * compiler arbitrates when the branch goes live.
 */
@ExtensionImpl
public class HaxeDocFenceCompletionBlocker extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  @Override
  public void fillCompletionVariants(CompletionParameters parameters, CompletionResultSet result) {
    if (AnnotatorUtil.isInDocCodeFragment(parameters.getPosition())) {
      result.stopHere();
    }
  }
}
