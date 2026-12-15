package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.HaxeUsingStatement;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

/**
 * Stub for using statements.
 * Stores the qualified path text of the using declaration.
 */
public class HaxeUsingStub extends StubBase<HaxeUsingStatement> {

  private final String usingPath;

  public HaxeUsingStub(StubElement parent,
                        IElementType elementType,
                        @Nullable String usingPath) {
    super(parent, (IStubElementType) elementType);
    this.usingPath = usingPath;
  }

  @Nullable
  public String getUsingPath() {
    return usingPath;
  }
}

