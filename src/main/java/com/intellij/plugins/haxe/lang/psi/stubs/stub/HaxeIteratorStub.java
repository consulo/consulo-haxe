package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.impl.HaxeIterator;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;

/**
 * MLO: comment:
 * Made iterator into a stub just so we don't need to have and maintain 2 different AbstractHaxeNamedComponent variants
 * (one for stubbed PSI and one for none stubbed)
 */
public class HaxeIteratorStub extends StubBase<HaxeIterator> {

  public HaxeIteratorStub(StubElement parent, IElementType elementType) {
    super(parent, (IStubElementType) elementType);
  }
}

