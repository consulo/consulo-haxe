package com.intellij.plugins.haxe.lang.psi.stubs.factories;

import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeModuleImpl;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeModuleStub;
import consulo.language.psi.stub.StubElement;
import com.intellij.psi.stubs.StubElementFactory;
import com.intellij.plugins.haxe.lang.lexer.HaxeElementType;

public class HaxeModuleStubFactory implements StubElementFactory<HaxeModuleStub, HaxeModule> {

  private final HaxeElementType myElementType;

  public HaxeModuleStubFactory(HaxeElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public HaxeModule createPsi(HaxeModuleStub stub) {
    return new HaxeModuleImpl(stub, myElementType);
  }

  @Override
  public HaxeModuleStub createStub(HaxeModule psi, StubElement parentStub) {
    return new HaxeModuleStub(parentStub, myElementType);
  }
}