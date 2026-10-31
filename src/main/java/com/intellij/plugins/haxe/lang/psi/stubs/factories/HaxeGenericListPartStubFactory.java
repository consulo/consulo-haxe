package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeGenericListPartStub;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;
import org.jspecify.annotations.NonNull;

import java.util.function.BiFunction;

public class HaxeGenericListPartStubFactory implements StubElementFactory<HaxeGenericListPartStub, HaxeClass> {

  private final HaxeElementType myElementType;
  private final BiFunction<HaxeGenericListPartStub, HaxeElementType, ? extends HaxeClass> myPsiCreator;

  public HaxeGenericListPartStubFactory(
    HaxeElementType elementType,
    BiFunction<HaxeGenericListPartStub, HaxeElementType, ? extends HaxeClass> psiCreator) {
    myElementType = elementType;
    myPsiCreator = psiCreator;
  }



  @Override
  public HaxeClass createPsi(HaxeGenericListPartStub stub) {
    return myPsiCreator.apply(stub, myElementType);
  }

  @Override
  public HaxeGenericListPartStub createStub(HaxeClass psi, StubElement<?> parentStub) {
    return new HaxeGenericListPartStub(parentStub, myElementType, psi.getName());
  }
}