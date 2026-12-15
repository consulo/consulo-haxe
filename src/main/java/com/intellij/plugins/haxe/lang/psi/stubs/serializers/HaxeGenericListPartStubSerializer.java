package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeGenericListPartStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxeGenericListPartStubSerializer implements StubSerializer<HaxeGenericListPartStub> {

  private final IElementType myElementType;

  public HaxeGenericListPartStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.generic." + myElementType;
  }

  @Override
  public void serialize(HaxeGenericListPartStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getName());
  }

  @Override
  public HaxeGenericListPartStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef nameRef = dataStream.readName();
    String name = nameRef != null ? nameRef.getString() : null;
    return new HaxeGenericListPartStub(parentStub, myElementType, name);
  }

  @Override
  public void indexStub(HaxeGenericListPartStub stub, IndexSink sink) {
    // NOOP — no stub indexes for type parameter elements.
  }
}