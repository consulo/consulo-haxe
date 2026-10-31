/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017 Eric Bishton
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
package com.intellij.plugins.haxe.lang.parser;

import consulo.language.ast.ASTNode;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiParser;
import consulo.language.lexer.Lexer;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.lexer.HaxeLexer;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.language.file.FileViewProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.ast.IFileElementType;
import consulo.language.ast.TokenSet;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.version.LanguageVersion;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeTokenTypesFactory;

@ExtensionImpl
public class HaxeParserDefinition implements ParserDefinition {

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    // Consulo: no project here; the file's conditional compilation context is applied by HaxeFileElementType
    return new HaxeLexer((Project)null);
  }

  @Override
  public PsiParser createParser(LanguageVersion languageVersion) {
    return new HaxeParserWrapper();
  }

  public IFileElementType getFileNodeType() {
    return HaxeTokenTypeSets.HAXE_FILE;
  }

  @Override
  public TokenSet getWhitespaceTokens(LanguageVersion languageVersion) {
    return HaxeTokenTypeSets.WHITESPACES;
  }

  @Override
  public TokenSet getCommentTokens(LanguageVersion languageVersion) {
    return HaxeTokenTypeSets.COMMENTS;
  }

  @Override
  public TokenSet getStringLiteralElements(LanguageVersion languageVersion) {
    return HaxeTokenTypeSets.STRINGS;
  }

  public PsiElement createElement(ASTNode node) {
    return HaxeTokenTypesFactory.createElement(node);
  }

  public PsiFile createFile(FileViewProvider viewProvider) {
    return new HaxeFile(viewProvider);
  }
}
