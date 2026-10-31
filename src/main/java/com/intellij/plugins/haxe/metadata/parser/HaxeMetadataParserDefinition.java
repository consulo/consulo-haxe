/*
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
package com.intellij.plugins.haxe.metadata.parser;

import consulo.language.ast.ASTNode;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiParser;
import consulo.language.lexer.Lexer;
import consulo.language.version.LanguageVersion;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.metadata.lexer.HaxeMetadataLexer;
import com.intellij.plugins.haxe.metadata.lexer.HaxeMetadataTokenTypes;
import consulo.language.file.FileViewProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.ast.IFileElementType;
import consulo.language.ast.TokenSet;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTokenTypesFactory;
import com.intellij.plugins.haxe.metadata.HaxeMetadataLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeMetadataParserDefinition implements ParserDefinition {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeMetadataLanguage.INSTANCE;
  }

  public HaxeMetadataParserDefinition() {
  }

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    return new HaxeMetadataLexer();
  }

  @Override
  public PsiParser createParser(LanguageVersion languageVersion) {
    return new HaxeMetadataParser();
  }

  @Override
  public IFileElementType getFileNodeType() {
    return HaxeTokenTypeSets.HAXE_FILE;
  }

  @Override
  public TokenSet getCommentTokens(LanguageVersion languageVersion) {
    return TokenSet.EMPTY;
  }

  @Override
  public TokenSet getStringLiteralElements(LanguageVersion languageVersion) {
    return TokenSet.EMPTY;
  }

  @Override
  public PsiElement createElement(ASTNode node) {
    return HaxeMetadataTokenTypesFactory.createElement(node);
  }

  @Override
  public PsiFile createFile(FileViewProvider viewProvider) {
    return new HaxeFile(viewProvider);
  }

  // Required to build for 16x versions.
  @Override
  public TokenSet getWhitespaceTokens(LanguageVersion languageVersion) {
    return HaxeTokenTypeSets.WHITESPACES;
  }
}
