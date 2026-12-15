package com.intellij.plugins.haxe.buildsystem.hxml.psi.mixin;

import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.ast.ASTNode;
import consulo.document.util.TextRange;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;

public abstract class HxmlReference extends ASTWrapperPsiElement implements PsiReference {
    public HxmlReference(ASTNode node) {
        super(node);
    }

    public abstract @Nullable PsiFile resolveFileReference();

    @Override
    public PsiElement getElement() {
        return this;
    }

    @Override
    public TextRange getRangeInElement() {
        return new TextRange(0, getTextLength());
    }


    @Override
    public String getCanonicalText() {
        return getText();
    }

    @Override
    public PsiElement handleElementRename(String newElementName) throws IncorrectOperationException {
        throw new IncorrectOperationException();
    }

    @Override
    public PsiElement bindToElement(PsiElement element) throws IncorrectOperationException {
        throw new IncorrectOperationException();
    }

    @Override
    public boolean isSoft() {
        return false;
    }
}
