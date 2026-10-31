package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeEmptyContainerStub;
import consulo.language.psi.PsiElement;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.NonNull;

import java.util.function.BiFunction;

public class HaxeContainerStubFactory<P extends PsiElement> implements StubElementFactory<HaxeEmptyContainerStub<P>, P> {

  private final HaxeElementType myElementType;
  private final BiFunction<HaxeEmptyContainerStub<P>, HaxeElementType, P> myPsiCreator;

  public HaxeContainerStubFactory(HaxeElementType elementType,
                                  BiFunction<HaxeEmptyContainerStub<P>, HaxeElementType, P> psiCreator) {
    myElementType = elementType;
    myPsiCreator = psiCreator;
  }

  @Override
  public P createPsi(HaxeEmptyContainerStub<P> stub) {
    return myPsiCreator.apply(stub, myElementType);
  }

  @Override
  public HaxeEmptyContainerStub<P> createStub(P psi, StubElement<?> parentStub) {
    return new HaxeEmptyContainerStub<>(parentStub, myElementType);
  }
}