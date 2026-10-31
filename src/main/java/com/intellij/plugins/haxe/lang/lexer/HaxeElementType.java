/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2020 Eric Bishton
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.lang.lexer;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.metadata.HaxeMetadataLanguage;
import consulo.haxe.psi.stub.HaxeStubBridge;
import consulo.haxe.psi.stub.StubElementFactory;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import org.jspecify.annotations.Nullable;

import java.io.IOException;

/**
 * Consulo: every Haxe element type is an {@link IStubElementType} (Consulo has no separate stub registry);
 * stub (de)serialization and creation delegate to what upstream registers via
 * {@link com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubRegistryExtension} - see {@link HaxeStubBridge}.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class HaxeElementType extends IStubElementType<StubElement, PsiElement> {

  public HaxeElementType(String debugName) {
    super(debugName, HaxeLanguage.INSTANCE);
  }

  public static IElementType createToken(String name) {
    if ("EMBEDDED_META".equals(name)) {
      return new HaxeEmbeddedElementType(name, HaxeMetadataLanguage.INSTANCE);
    }
    //TODO try to make CONDITIONAL_STATEMENT_ID a token that can have docs
    return new HaxeElementType(name);
  }

  // Consulo: must not touch the stub bridge - it is called from the IStubElementType constructor
  @Override
  public String getExternalId() {
    return "haxe." + super.toString();
  }

  @Override
  public boolean shouldCreateStub(ASTNode node) {
    StubElementFactory factory = HaxeStubBridge.get().getFactory(this);
    return factory != null && factory.shouldCreateStub(node);
  }

  @Override
  public PsiElement createPsi(StubElement stub) {
    return factoryOrFail().createPsi(stub);
  }

  @Override
  public StubElement createStub(PsiElement psi, StubElement parentStub) {
    return factoryOrFail().createStub(psi, parentStub);
  }

  @Override
  public void serialize(StubElement stub, StubOutputStream dataStream) throws IOException {
    serializerOrFail().serialize(stub, dataStream);
  }

  @Override
  public StubElement deserialize(StubInputStream dataStream, @Nullable StubElement parentStub) throws IOException {
    return (StubElement)serializerOrFail().deserialize(dataStream, parentStub);
  }

  @Override
  public void indexStub(StubElement stub, IndexSink sink) {
    serializerOrFail().indexStub(stub, sink);
  }

  private StubElementFactory factoryOrFail() {
    StubElementFactory factory = HaxeStubBridge.get().getFactory(this);
    if (factory == null) {
      throw new IllegalStateException("No stub factory registered for " + this);
    }
    return factory;
  }

  private StubSerializer serializerOrFail() {
    StubSerializer serializer = HaxeStubBridge.get().getSerializer(this);
    if (serializer == null) {
      throw new IllegalStateException("No stub serializer registered for " + this);
    }
    return serializer;
  }

  public String asCode() {
    // Because the debug string is pretty much what we want anyway,
    // we'll just use that for now.
    return super.toString();
  }
}
