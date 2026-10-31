package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeClassStub;
import com.intellij.plugins.haxe.model.HaxeGenericParamModel;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;
import consulo.application.util.CachedValuesManager;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;
import consulo.language.psi.util.LanguageCachedValueUtil;

public abstract class HaxeTypeParameterDeclarationPsiMixinImpl extends AbstractHaxePsiClass implements HaxeTypeParameterDeclaration {
  private HaxeTypeParameterScope scope;

  public HaxeTypeParameterDeclarationPsiMixinImpl(ASTNode node) {
    super(node);
  }

  public HaxeTypeParameterDeclarationPsiMixinImpl(HaxeClassStub stub, IElementType type) {
    super(stub, type);
  }

  @Override
  public @Nullable HaxeGenericParam getGenericParam() {
    return null;
  }

  @Override
  public boolean isTypeParameter() {
    return true;
  }

  @Override
  public HaxeNamedComponent getOwner() {
    HaxeMethod methodDeclaration = PsiTreeUtil.getParentOfType(this, HaxeMethodDeclaration.class);
    if (methodDeclaration != null) return methodDeclaration;
    return PsiTreeUtil.getStubOrPsiParentOfType(this, HaxeClass.class);
  }


  public HaxeGenericParamModel getModel() {
    return (HaxeGenericParamModel)super.getModel();
  }

  @Override
  public HaxeTypeParameterScope getTypeParameterScope() {
    if(scope != null) return scope;
    if(getOwner() instanceof HaxeMethod) {
      scope =  HaxeTypeParameterScope.METHOD;
    }else {
      scope = HaxeTypeParameterScope.CLASS;
    }
    return scope;
  }

  @Override
  public String getQualifiedName() {
    return LanguageCachedValueUtil.getProjectPsiDependentCache(this, HaxeTypeParameterDeclarationPsiMixinImpl::getCachedQualifiedName);
  }

  private static String getCachedQualifiedName(HaxeTypeParameterDeclarationPsiMixinImpl psi) {
    HaxeNamedComponent owner = psi.getOwner();
    if (owner instanceof HaxeClass haxeClass) {
      return haxeClass.getQualifiedName() + ":" + psi.getName();
    } else if (owner instanceof HaxeMethod method) {
      if (method.getContainingClass() instanceof HaxeClass haxeClass) {
        return haxeClass.getQualifiedName() + "#" + method.getName() + ":" + psi.getName();
      }
    }
    return HaxeComponentType.getPresentableName(psi);
  }

// when debugging its useful to se the q-name so keeping this  around for now
//  @Override
//  public String toString() {
//    return super.toString() + "(" + getQualifiedName() + ")";
//  }
}
