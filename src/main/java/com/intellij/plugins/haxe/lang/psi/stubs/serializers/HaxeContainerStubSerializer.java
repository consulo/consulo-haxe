package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeEmptyContainerStub;
import consulo.language.psi.PsiElement;
import com.intellij.psi.stubs.EmptyStubSerializer;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.NonNull;

public class HaxeContainerStubSerializer<P extends PsiElement> implements EmptyStubSerializer<HaxeEmptyContainerStub<P>> {

  private final IElementType myElementType;

  public HaxeContainerStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.container." + myElementType;
  }

  @Override
  public @NonNull HaxeEmptyContainerStub<P> instantiate(StubElement<?> element) {
    return new HaxeEmptyContainerStub<>(element, myElementType);
  }

  @Override
  public void indexStub(HaxeEmptyContainerStub<P> stub, IndexSink sink) {
    // NOOP — no stub indexes for type sub-tree elements.
  }
}