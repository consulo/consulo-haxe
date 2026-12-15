package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.stubs.index.fqn.HaxeFullyQualifiedClassNameStubIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.fqn.HaxeFullyQualifiedParameterNameStubIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeParameterStub;
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import com.intellij.plugins.haxe.model.HaxeModel;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxeParameterStubSerializer implements StubSerializer<HaxeParameterStub> {

  private final IElementType myElementType;

  public HaxeParameterStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.parameter." + myElementType;
  }

  @Override
  public void serialize(HaxeParameterStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getName());
    dataStream.writeVarInt(stub.getFlags());
  }

  @Override
  public HaxeParameterStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef nameRef = dataStream.readName();
    int flags = dataStream.readVarInt();
    String name = nameRef != null ? nameRef.getString() : null;
    return new HaxeParameterStub(parentStub, myElementType, name, flags);
  }

  @Override
  public void indexStub(HaxeParameterStub stub, IndexSink sink) {
    if (HaxeIndexUtil.fileBelongToPlatformSpecificStd(stub)) {
      return;
    }

    HaxeModel model = stub.getPsi().getModel();
    if(model != null) {
      FullyQualifiedInfo qualifiedInfo = model.getQualifiedInfo();
      sink.occurrence(HaxeFullyQualifiedParameterNameStubIndex.KEY, qualifiedInfo.getQualifiedName(true));
    }
  }
}