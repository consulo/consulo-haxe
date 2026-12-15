/*
 * Copyright 2000-2013 JetBrains s.r.o.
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

import consulo.annotation.access.RequiredReadAction;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IReparseableElementType;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiBuilderFactory;
import consulo.language.parser.PsiParser;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.version.LanguageVersion;
import consulo.language.version.LanguageVersionUtil;

import java.util.Objects;

public class HaxeLazyParseableElementType extends IReparseableElementType {
  public HaxeLazyParseableElementType(String debugName,
                                      Language language) {
    super(debugName, language);
  }

  /**
   * Consulo: the platform parses a chameleon with the language version of the PSI around it, and its lexer
   * comes from that version's language. The metadata chameleons sit in Haxe code - and under an error
   * element, whose version is the one of {@code Language.ANY} (no parser definition at all). The version
   * used here is always one of the chameleon's own language, as IntelliJ uses that language's lexer.
   */
  @Override
  @RequiredReadAction
  protected ASTNode doParseContents(ASTNode chameleon, PsiElement psi) {
    Language language = getLanguageForParser(psi);
    LanguageVersion languageVersion = languageVersionFor(chameleon, psi, language);
    PsiBuilder builder = PsiBuilderFactory.getInstance()
      .createBuilder(psi.getProject(), chameleon, null, language, languageVersion, chameleon.getChars());
    PsiParser parser = Objects.requireNonNull(ParserDefinition.forLanguage(language)).createParser(languageVersion);
    return parser.parse(this, builder, languageVersion).getFirstChildNode();
  }

  @RequiredReadAction
  private static LanguageVersion languageVersionFor(ASTNode chameleon, PsiElement psi, Language language) {
    LanguageVersion stored = chameleon.getUserData(LanguageVersion.KEY);
    if (stored != null && stored.getLanguage() == language) {
      return stored;
    }
    LanguageVersion around = psi.getLanguageVersion();
    if (around.getLanguage() == language) {
      return around;
    }
    PsiFile file = psi.getContainingFile();
    if (file != null && file.getLanguageVersion().getLanguage() == language) {
      return file.getLanguageVersion();
    }
    return LanguageVersionUtil.findDefaultVersion(language);
  }
}
