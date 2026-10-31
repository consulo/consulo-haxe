package com.intellij.plugins.haxe.lang.psi.stubs.serializers;

import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.stubs.index.fqn.HaxeFullyQualifiedClassNameStubIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.fqn.HaxeFullyQualifiedModuleNameStubIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeModuleStub;
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import com.intellij.plugins.haxe.model.HaxeModel;
import com.intellij.psi.stubs.EmptyStubSerializer;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.NonNull;

public class HaxeModuleStubSerializer implements EmptyStubSerializer<HaxeModuleStub> {

  private final IElementType myElementType;

  public HaxeModuleStubSerializer(IElementType elementType) {
    myElementType = elementType;
  }

  @Override
  public String getExternalId() {
    return "haxe.module." + myElementType;
  }

  @Override
  public @NonNull HaxeModuleStub instantiate(StubElement<?> element) {
    return new HaxeModuleStub(element, myElementType);
  }

  @Override
  public void indexStub(HaxeModuleStub stub, IndexSink sink) {
    if (HaxeIndexUtil.fileBelongToPlatformSpecificStd(stub)) {
      return;
    }

    HaxeModel model = stub.getPsi().getModel();
    if(model != null) {
      FullyQualifiedInfo qualifiedInfo = model.getQualifiedInfo();
      sink.occurrence(HaxeFullyQualifiedModuleNameStubIndex.KEY, qualifiedInfo.getQualifiedName(true));
    }
  }

}