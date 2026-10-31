package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubFilterUtil;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeComponentNameStub;
import consulo.language.psi.PsiElement;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.NonNull;

import java.util.function.BiFunction;

public class HaxeComponentNameStubFactory implements StubElementFactory<HaxeComponentNameStub, HaxeComponentName> {

  private final HaxeElementType myElementType;
  private final BiFunction<HaxeComponentNameStub, HaxeElementType, ? extends HaxeComponentName> myPsiCreator;

  public HaxeComponentNameStubFactory(HaxeElementType elementType,
                                      BiFunction<HaxeComponentNameStub, HaxeElementType, ? extends HaxeComponentName> psiCreator) {
    myElementType = elementType;
    myPsiCreator = psiCreator;
  }


  @Override
  public HaxeComponentName createPsi(HaxeComponentNameStub stub) {
    return myPsiCreator.apply(stub, myElementType);
  }

  @Override
  public @NonNull HaxeComponentNameStub createStub(@NonNull HaxeComponentName psi,
                                                   StubElement<? extends PsiElement> parentStub) {
    return new HaxeComponentNameStub(parentStub, myElementType, psi.getName());
  }
}