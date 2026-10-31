package com.intellij.plugins.haxe.lang.psi.fakes;

import com.intellij.openapi.util.Key;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import consulo.language.psi.SyntheticElement;
import consulo.language.impl.psi.FakePsiElement;
import consulo.language.psi.meta.PsiMetaOwner;
import consulo.language.psi.meta.PsiPresentableMetaData;

public abstract class HaxeFakePsiElement extends FakePsiElement implements SyntheticElement //, PsiPresentableMetaData, PsiMetaOwner {
{
    public static final Key<HaxeFakePsiElement> FAKE_PSI_KEY = Key.create("HaxeFakePsiElement");

    public abstract String getDocsText();
    public abstract HaxeNamedComponent getDocsPsi();
}
