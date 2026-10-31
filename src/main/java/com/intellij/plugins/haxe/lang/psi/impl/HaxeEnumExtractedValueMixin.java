package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeReferenceExpressionStub;
import com.intellij.plugins.haxe.model.HaxeBaseMemberModel;
import com.intellij.plugins.haxe.model.HaxeEnumExtractedValueElementModel;
import com.intellij.plugins.haxe.model.HaxeModel;
import com.intellij.plugins.haxe.model.HaxeModelTarget;
import consulo.language.psi.PsiElement;
import consulo.content.scope.SearchScope;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

public abstract class HaxeEnumExtractedValueMixin extends HaxeReferenceImpl implements HaxeNamedComponent, HaxeModelTarget {

  private HaxeBaseMemberModel _model = null;

  public HaxeEnumExtractedValueMixin(ASTNode node) {
    super(node);
  }

  public HaxeEnumExtractedValueMixin(HaxeReferenceExpressionStub stub, IStubElementType stubType) {
    super(stub, stubType);
  }

  @Override
  public HaxeModel getModel() {
    if (_model == null || !_model.isValid()) {
      _model = new HaxeEnumExtractedValueElementModel(this);
    }
    return _model;
  }


  @Override
  public @Nullable HaxeNamedComponent getTypeComponent() {
    return this;
  }

  @Override
  public boolean isPublic() {
    return false;
  }

  @Override
  public boolean isStatic() {
    return false;
  }

  @Override
  public boolean isOverride() {
    return false;
  }

  @Override
  public boolean isOverload() {
    return false;
  }

  @Override
  public boolean isInline() {
    return false;
  }

  @Override
  public boolean isDynamic() {
    return false;
  }

  @Override
  public String filterName() {
    return _model.getName();
  }

  @Override
  public PsiElement getModiferPsi(IElementType tokenType) {
    return null;
  }

  @Override
  public HaxeComponentType getComponentType() {
    return HaxeComponentType.VARIABLE;
  }

  /** The name element's scope, which owns the rule, as for every other component. */
  @Override
  public SearchScope getUseScope() {
    final HaxeComponentName componentName = getComponentName();
    return componentName != null ? componentName.getUseScope() : super.getUseScope();
  }
}
