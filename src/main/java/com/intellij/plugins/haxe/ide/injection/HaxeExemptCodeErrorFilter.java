package com.intellij.plugins.haxe.ide.injection;

import consulo.language.editor.HighlightErrorFilter;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import consulo.language.psi.PsiErrorElement;
import consulo.annotation.component.ExtensionImpl;

/**
 * Analysis-exempt code (doc-comment fences, inactive conditional branches)
 * shows no parse errors: incomplete samples and other-target code are normal
 * there.
 */
@ExtensionImpl
public class HaxeExemptCodeErrorFilter extends HighlightErrorFilter {

  @Override
  public boolean shouldHighlightErrorElement(PsiErrorElement element) {
    return !AnnotatorUtil.isInAnalysisExemptCode(element);
  }
}
