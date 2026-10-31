package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.stubs.index.specialized.HaxeImportHxStubIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeFileStub;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import consulo.index.io.StringRef;
import org.jspecify.annotations.NonNull;

import java.io.IOException;

public class HaxeFileStubSerializer implements StubSerializer<HaxeFileStub> {

  @Override
  public String getExternalId() {
    return "haxe.file";
  }

  @Override
  public void serialize(HaxeFileStub stub, StubOutputStream dataStream) throws IOException {
    dataStream.writeName(stub.getFileName());
  }

  @Override
  public HaxeFileStub deserialize(StubInputStream dataStream, StubElement parentStub) throws IOException {
    StringRef stringRef = dataStream.readName();
    return new HaxeFileStub(null, stringRef.getString());
  }

  @Override
  public void indexStub(@NonNull HaxeFileStub stub, IndexSink sink) {
    if (HaxeFile.isImportHx(stub.getFileName())) {
      sink.occurrence(HaxeImportHxStubIndex.KEY, stub.getPackageName());
    }
  }
}