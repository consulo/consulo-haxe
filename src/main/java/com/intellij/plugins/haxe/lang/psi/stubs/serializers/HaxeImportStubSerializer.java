package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeImportStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxeImportStubSerializer implements StubSerializer<HaxeImportStub> {

  private final IElementType myElementType;

  public HaxeImportStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.import." + myElementType;
  }

  @Override
  public void serialize(HaxeImportStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getImportPath());
    dataStream.writeBoolean(stub.hasWildcard());
    dataStream.writeName(stub.getAlias());
  }

  @Override
  public HaxeImportStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef pathRef = dataStream.readName();
    boolean hasWildcard = dataStream.readBoolean();
    StringRef aliasRef = dataStream.readName();
    String path = pathRef != null ? pathRef.getString() : null;
    String alias = aliasRef != null ? aliasRef.getString() : null;
    return new HaxeImportStub(parentStub, myElementType, path, hasWildcard, alias);
  }

  @Override
  public void indexStub(HaxeImportStub stub, IndexSink sink) {
    // NOOP
  }
}