package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import consulo.language.psi.PsiElement;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;

/** Stub for container PSI elements that hold no data of their own. */
public class HaxeEmptyContainerStub<T extends PsiElement> extends StubBase<T> {
  public HaxeEmptyContainerStub(StubElement<?> parent, IElementType elementType) {
    super(parent, (IStubElementType) elementType);
  }
}
