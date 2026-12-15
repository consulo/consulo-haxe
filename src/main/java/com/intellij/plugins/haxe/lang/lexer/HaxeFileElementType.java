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

import consulo.language.ast.ASTNode;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiBuilderFactory;
import consulo.language.parser.PsiParser;
import consulo.language.lexer.Lexer;
import consulo.language.psi.stub.IStubFileElementType;
import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.PsiFileStub;
import consulo.language.psi.stub.StubBuilder;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.version.LanguageVersion;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubDefinition;
import com.intellij.plugins.haxe.lang.psi.stubs.serializers.HaxeFileStubSerializer;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeFileStub;
import consulo.language.psi.PsiElement;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.io.IOException;

/**
 * The Haxe file node. Parses with a lexer whose {@code #if} evaluation
 * follows the file's own resolve context ({@link HaxeLexer#forFile}); the
 * platform's default would take the parser definition's project-wide lexer.
 * <p>
 * Consulo: also the stub file element type - upstream splits this into
 * {@link HaxeStubDefinition} (LanguageStubDefinition) and {@link HaxeFileStubSerializer}.
 */
public final class HaxeFileElementType extends IStubFileElementType<HaxeFileStub> {
  private final HaxeStubDefinition myStubDefinition = new HaxeStubDefinition();
  private final HaxeFileStubSerializer mySerializer = new HaxeFileStubSerializer();

  public HaxeFileElementType() {
    super("HAXEFILE", HaxeLanguage.INSTANCE);
  }

  @Override
  protected ASTNode doParseContents(ASTNode chameleon, PsiElement psi) {
    Project project = psi.getProject();
    Lexer lexer = HaxeLexer.forFile(project, psi.getContainingFile());
    LanguageVersion languageVersion = psi.getLanguageVersion();
    PsiBuilder builder = PsiBuilderFactory.getInstance()
      .createBuilder(project, chameleon, lexer, HaxeLanguage.INSTANCE, languageVersion, chameleon.getChars());
    PsiParser parser = ParserDefinition.forLanguage(HaxeLanguage.INSTANCE).createParser(languageVersion);
    return parser.parse(this, builder, languageVersion).getFirstChildNode();
  }

  @Override
  public StubBuilder getBuilder() {
    return myStubDefinition.getBuilder();
  }

  @Override
  public int getStubVersion() {
    return myStubDefinition.getStubVersion();
  }

  @Override
  public boolean shouldBuildStubFor(VirtualFile file) {
    return myStubDefinition.shouldBuildStubFor(file);
  }

  @Override
  public String getExternalId() {
    return mySerializer.getExternalId();
  }

  @Override
  public void serialize(HaxeFileStub stub, StubOutputStream dataStream) throws IOException {
    mySerializer.serialize(stub, dataStream);
  }

  @Override
  public HaxeFileStub deserialize(StubInputStream dataStream, @Nullable StubElement parentStub) throws IOException {
    return mySerializer.deserialize(dataStream, parentStub);
  }

  @Override
  public void indexStub(PsiFileStub stub, IndexSink sink) {
    mySerializer.indexStub((HaxeFileStub)stub, sink);
  }
}
