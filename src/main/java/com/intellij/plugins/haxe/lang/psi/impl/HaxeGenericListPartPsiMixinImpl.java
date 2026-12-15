package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeClassStub;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeGenericListPartStub;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

/**
 * Note: this is a Stub mixin as GenericListPart is treated as a class/Type
 * (HaxeTypeParameterDeclarationPsiMixinImpl -> AbstractHaxePsiClass -> HaxeStubBasedNamedComponent)
 */
public abstract class HaxeGenericListPartPsiMixinImpl extends HaxeTypeParameterDeclarationPsiMixinImpl {

  public HaxeGenericListPartPsiMixinImpl(ASTNode node) {
    super(node);
  }

  public HaxeGenericListPartPsiMixinImpl(HaxeClassStub stub, IElementType type) {
    super(stub, type);
  }

  @Override
  @Nullable
  public HaxeGenericListPartStub getStub() {
    HaxeClassStub stub = super.getStub();
    return stub instanceof HaxeGenericListPartStub ? (HaxeGenericListPartStub) stub : null;
  }
}
