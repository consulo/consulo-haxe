package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.haxe.java.psi.PsiAnnotation;
import consulo.haxe.java.psi.PsiType;
import consulo.haxe.java.psi.PsiTypeVisitor;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;
import consulo.haxe.java.psi.PsiNameHelper;

public class HaxePsiPrimitiveType extends PsiType {
  private final String myName;

  public HaxePsiPrimitiveType(String name, PsiAnnotation [] annotations) {
    super(annotations);
    myName = name;
  }

  @Override
  public String getPresentableText() {
    return getText(false, false);
  }


  @Override
  public String getCanonicalText(boolean annotated) {
    return getText(true, annotated);
  }

  @Override
  public String getCanonicalText() {
    return null;
  }

  @Override
  public String getInternalCanonicalText() {
    return getCanonicalText(true);
  }

  private String getText(boolean qualified, boolean annotated) {
    PsiAnnotation[] annotations = annotated ? getAnnotations() : PsiAnnotation.EMPTY_ARRAY;
    if (annotations.length == 0) return myName;

    StringBuilder sb = new StringBuilder();
    PsiNameHelper.appendAnnotations(sb, annotations, qualified);
    sb.append(myName);
    return sb.toString();
  }

  @Override
  public boolean isValid() {
    for (PsiAnnotation annotation : getAnnotations()) {
      if (!annotation.isValid()) return false;
    }
    return true;
  }

  @Override
  public boolean equalsToText(String text) {
    return myName.equals(text);
  }

  @Override
  public <A> A accept(PsiTypeVisitor<A> visitor) {
    return visitor.visitType(this);
  }


  @Override
  public @Nullable GlobalSearchScope getResolveScope() {
    return null;
  }

  @Override
  public PsiType [] getSuperTypes() {
    return EMPTY_ARRAY;
  }
}
