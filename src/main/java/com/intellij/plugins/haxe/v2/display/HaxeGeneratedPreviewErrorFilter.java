package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.HighlightErrorFilter;
import consulo.language.psi.PsiErrorElement;
import consulo.language.psi.PsiFile;
import consulo.annotation.component.ExtensionImpl;

/**
 * Generated-code previews show no parse errors: the compiler's dump printer
 * writes a few constructs no Haxe parser accepts (a comma between catch
 * clauses, a case body without its semicolon), and nobody can fix a
 * read-only reconstruction anyway.
 */
@ExtensionImpl
public final class HaxeGeneratedPreviewErrorFilter extends HighlightErrorFilter {

  @Override
  public boolean shouldHighlightErrorElement(PsiErrorElement element) {
    PsiFile file = element.getContainingFile();
    return file == null || !HaxeGeneratedCodePreview.isPreview(file.getVirtualFile());
  }
}
