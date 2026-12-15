package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeUsingStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxeUsingStubSerializer implements StubSerializer<HaxeUsingStub> {

  private final IElementType myElementType;

  public HaxeUsingStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.using." + myElementType;
  }

  @Override
  public void serialize(HaxeUsingStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getUsingPath());
  }

  @Override
  public HaxeUsingStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef pathRef = dataStream.readName();
    String path = pathRef != null ? pathRef.getString() : null;
    return new HaxeUsingStub(parentStub, myElementType, path);
  }

  @Override
  public void indexStub(HaxeUsingStub stub, IndexSink sink) {
  }
}