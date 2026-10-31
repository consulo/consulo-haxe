package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeReferenceExpressionStub;
import consulo.language.psi.PsiElement;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.NonNull;

import java.util.function.BiFunction;


public class HaxeReferenceExpressionStubFactory implements StubElementFactory<HaxeReferenceExpressionStub, HaxeReferenceExpression> {

  private final HaxeElementType myElementType;
  private final BiFunction<HaxeReferenceExpressionStub, HaxeElementType, ? extends HaxeReferenceExpression> myPsiCreator;

  public HaxeReferenceExpressionStubFactory(HaxeElementType elementType,
                                            BiFunction<HaxeReferenceExpressionStub, HaxeElementType, ? extends HaxeReferenceExpression> psiCreator) {
    myElementType = elementType;
    myPsiCreator = psiCreator;
  }


  @Override
  public HaxeReferenceExpression createPsi(HaxeReferenceExpressionStub stub) {
    return myPsiCreator.apply(stub, myElementType);
  }

  @Override
  public @NonNull HaxeReferenceExpressionStub createStub(@NonNull HaxeReferenceExpression psi,
                                                         StubElement<? extends PsiElement> parentStub) {
    return new HaxeReferenceExpressionStub(parentStub, myElementType, psi.getText());
  }
}