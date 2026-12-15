package com.intellij.plugins.haxe.ide.annotator.color;

import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import consulo.language.ast.ASTNode;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.application.dumb.DumbAware;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import consulo.language.psi.PsiElement;


public class HaxeInvalidEscapeAnnotator implements Annotator , DumbAware {

  @Override
  public void annotate(PsiElement element, AnnotationHolder holder) {
    if (AnnotatorUtil.shouldSkipColorAnnotation(element)) return;

    if (element instanceof HaxeStringLiteralExpression literal) {
      ASTNode node = literal.getNode();
      ASTNode childByType = node.findChildByType(HaxeTokenTypes.STRING_INVALID_ESCAPE);
      while(childByType != null) {
        holder.newAnnotation(HighlightSeverity.ERROR, HaxeBundle.message("haxe.inspections.string.escape.illegal"))
                .range(childByType)
                .create();
        // find next
        childByType = node.findChildByType(HaxeTokenTypes.STRING_INVALID_ESCAPE, childByType.getTreeNext());
      }
    }



  }
}
