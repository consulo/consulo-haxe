package com.intellij.plugins.haxe.buildsystem.hxml.psi.mixin;

import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.hxml.psi.HXMLMain;
import com.intellij.plugins.haxe.hxml.psi.HXMLQualifiedName;
import consulo.language.psi.PsiReference;
import org.jspecify.annotations.Nullable;

/** A type path in an hxml file; after {@code -main} it refers to the class the build starts from. */
public abstract class HxmlQualifiedNameMixin extends ASTWrapperPsiElement {

  public HxmlQualifiedNameMixin(ASTNode node) {
    super(node);
  }

  @Override
  public @Nullable PsiReference getReference() {
    if (getParent() instanceof HXMLMain && this instanceof HXMLQualifiedName typePath) {
      return new HxmlMainClassReference(typePath);
    }
    return null;
  }
}
