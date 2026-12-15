package com.intellij.plugins.haxe.lang.parser;

import consulo.language.psi.PsiElement;
import org.jspecify.annotations.Nullable;

public interface HaxeLazyWithOwner {
    @Nullable PsiElement getOwner();
}
