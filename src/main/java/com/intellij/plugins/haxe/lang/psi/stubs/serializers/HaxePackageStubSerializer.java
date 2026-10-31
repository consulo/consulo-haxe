package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxePackageStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.language.ast.IElementType;
import consulo.index.io.StringRef;

import java.io.IOException;

public class HaxePackageStubSerializer implements StubSerializer<HaxePackageStub> {

  private final IElementType myElementType;

  public HaxePackageStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.package." + myElementType;
  }

  @Override
  public void serialize(HaxePackageStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getPackageName());
  }

  @Override
  public HaxePackageStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef packageNameRef = dataStream.readName();
    String packageName = packageNameRef != null ? packageNameRef.getString() : null;
    return new HaxePackageStub(parentStub, myElementType, packageName);
  }

  @Override
  public void indexStub(HaxePackageStub stub, IndexSink sink) {
    // TODO mlo: consider index for package completion ?
  }
}