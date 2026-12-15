/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.buildsystem.hxml;

import consulo.language.ast.ASTNode;
import consulo.language.Language;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiParser;
import consulo.language.lexer.Lexer;
import consulo.project.Project;
import com.intellij.plugins.haxe.buildsystem.hxml.lexer.HXMLLexerAdapter;
import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.hxml.HXMLParser;
import com.intellij.plugins.haxe.hxml.psi.HXMLTypes;
import consulo.language.file.FileViewProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.ast.TokenType;
import consulo.language.ast.IFileElementType;
import consulo.language.ast.TokenSet;
import com.intellij.plugins.haxe.hxml.psi.impl.HXMLTypesFactory;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLLanguage;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.version.LanguageVersion;


/**
 * Created by eliasku on 8/8/14.
 */
@ExtensionImpl
public class HXMLParserDefinition implements ParserDefinition {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HXMLLanguage.INSTANCE;
  }

  public static final TokenSet WHITE_SPACES = TokenSet.create(TokenType.WHITE_SPACE);
  public static final TokenSet COMMENTS = TokenSet.create(HXMLTypes.COMMENT);

  public static final IFileElementType FILE = new IFileElementType(Language.<HXMLLanguage>findInstance(HXMLLanguage.class));

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    return new HXMLLexerAdapter();
  }

  @Override
  public TokenSet getWhitespaceTokens(LanguageVersion languageVersion) {
    return WHITE_SPACES;
  }

  @Override
  public TokenSet getCommentTokens(LanguageVersion languageVersion) {
    return COMMENTS;
  }

  @Override
  public TokenSet getStringLiteralElements(LanguageVersion languageVersion) {
    return TokenSet.EMPTY;
  }

  @Override
  public PsiParser createParser(LanguageVersion languageVersion) {
    return new HXMLParser();
  }

  @Override
  public IFileElementType getFileNodeType() {
    return FILE;
  }

  public PsiFile createFile(FileViewProvider viewProvider) {
    return new HXMLFile(viewProvider);
  }

  public PsiElement createElement(ASTNode node) {
    return HXMLTypesFactory.createElement(node);
  }
}
