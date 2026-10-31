package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeComponentNameStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxeComponentNameStubSerializer implements StubSerializer<HaxeComponentNameStub> {

  private final IElementType myElementType;

  public HaxeComponentNameStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.component." + myElementType;
  }

  @Override
  public void serialize(HaxeComponentNameStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getName());
  }

  @Override
  public HaxeComponentNameStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef name = dataStream.readName();
    return new HaxeComponentNameStub(parentStub, myElementType, name != null ? name.getString() : null);
  }

  @Override
  public void indexStub(HaxeComponentNameStub stub, IndexSink sink) {
  }
}