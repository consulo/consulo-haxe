package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

/** Stub for HaxeComponentName — stores the identifier name text. */
public class HaxeComponentNameStub extends StubBase<HaxeComponentName> {

  private final String name;

  public HaxeComponentNameStub(StubElement<?> parent, IElementType elementType,
                               @Nullable String name) {
    super(parent, (IStubElementType) elementType);
    this.name = name;
  }

  public String getName() {
    return name;
  }
}
