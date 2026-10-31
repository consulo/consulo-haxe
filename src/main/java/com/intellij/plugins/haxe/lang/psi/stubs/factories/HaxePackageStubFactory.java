package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import com.intellij.plugins.haxe.lang.psi.HaxePackageStatement;
import com.intellij.plugins.haxe.lang.psi.impl.HaxePackageStatementImpl;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxePackageStub;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;

public class HaxePackageStubFactory implements StubElementFactory<HaxePackageStub, HaxePackageStatement> {

  private final HaxeElementType myElementType;

  public HaxePackageStubFactory(HaxeElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public HaxePackageStatement createPsi(HaxePackageStub stub) {
    return new HaxePackageStatementImpl(stub, myElementType);
  }

  @Override
  public HaxePackageStub createStub(HaxePackageStatement psi, StubElement parentStub) {
    String packageName = psi.getPackageName();
    return new HaxePackageStub(parentStub, myElementType, packageName);
  }
}