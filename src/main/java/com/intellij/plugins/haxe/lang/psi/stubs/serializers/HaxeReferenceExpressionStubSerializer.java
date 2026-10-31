package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeReferenceExpressionStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxeReferenceExpressionStubSerializer implements StubSerializer<HaxeReferenceExpressionStub> {

  private final IElementType myElementType;

  public HaxeReferenceExpressionStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.reference." + myElementType;
  }

  @Override
  public void serialize(HaxeReferenceExpressionStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getText());
  }

  @Override
  public HaxeReferenceExpressionStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef text = dataStream.readName();
    return new HaxeReferenceExpressionStub(parentStub, myElementType, text.getString());
  }

  @Override
  public void indexStub(HaxeReferenceExpressionStub stub, IndexSink sink) {
  }
}