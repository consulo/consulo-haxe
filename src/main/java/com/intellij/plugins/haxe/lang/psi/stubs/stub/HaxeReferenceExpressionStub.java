package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

/** Stub for container PSI elements that hold no data of their own. */
public class HaxeReferenceExpressionStub extends StubBase<HaxeReferenceExpression> {

  private final String text;

  public HaxeReferenceExpressionStub(StubElement<?> parent, IElementType elementType, @Nullable String text) {
    super(parent, (IStubElementType) elementType);
    this.text = text;
  }

  public String getText() {
    return text;
  }
}
