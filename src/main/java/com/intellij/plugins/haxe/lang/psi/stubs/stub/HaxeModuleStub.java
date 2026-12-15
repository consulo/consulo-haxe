package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;

/**
 * Lightweight structural stub for the module rule.
 * Exists only so that child class/method/field stubs have a proper parent in the stub tree.
 */
public class HaxeModuleStub extends StubBase<HaxeModule> {

  public HaxeModuleStub(StubElement parent, IElementType elementType) {
    super(parent, (IStubElementType) elementType);
  }

}

