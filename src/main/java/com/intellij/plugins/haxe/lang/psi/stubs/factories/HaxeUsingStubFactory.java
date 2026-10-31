package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeUsingStatement;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeUsingStatementImpl;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeUsingStub;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;

public class HaxeUsingStubFactory implements StubElementFactory<HaxeUsingStub, HaxeUsingStatement> {

  private final HaxeElementType myElementType;

  public HaxeUsingStubFactory(HaxeElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public HaxeUsingStatement createPsi(HaxeUsingStub stub) {
    return new HaxeUsingStatementImpl(stub, myElementType);
  }

  @Override
  public HaxeUsingStub createStub(HaxeUsingStatement psi, StubElement parentStub) {
    HaxeReferenceExpression refExpr = psi.getReferenceExpression();
    String usingPath = refExpr != null ? refExpr.getText() : null;
    return new HaxeUsingStub(parentStub, myElementType, usingPath);
  }
}