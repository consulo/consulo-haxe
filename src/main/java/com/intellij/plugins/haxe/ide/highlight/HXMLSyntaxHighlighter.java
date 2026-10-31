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
package com.intellij.plugins.haxe.ide.highlight;

import consulo.language.lexer.FlexAdapter;
import consulo.language.lexer.Lexer;
import consulo.codeEditor.DefaultLanguageHighlighterColors;
import consulo.codeEditor.HighlighterColors;
import consulo.colorScheme.TextAttributesKey;
import consulo.language.editor.highlight.SyntaxHighlighterBase;
import com.intellij.plugins.haxe.hxml.lexer.HXMLLexer;
import com.intellij.plugins.haxe.hxml.psi.HXMLTypes;
import consulo.language.ast.TokenType;
import consulo.language.ast.IElementType;

import java.io.Reader;

import static consulo.colorScheme.TextAttributesKey.createTextAttributesKey;

public class HXMLSyntaxHighlighter extends SyntaxHighlighterBase {
  public static final TextAttributesKey KEY = createTextAttributesKey("SIMPLE_KEY", DefaultLanguageHighlighterColors.KEYWORD);
  public static final TextAttributesKey VALUE = createTextAttributesKey("SIMPLE_VALUE", DefaultLanguageHighlighterColors.STRING);
  public static final TextAttributesKey CLASS_NAME = createTextAttributesKey("SIMPLE_CLASS_NAME", DefaultLanguageHighlighterColors.CLASS_REFERENCE);
  public static final TextAttributesKey COMMENT = createTextAttributesKey("SIMPLE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT);
  public static final TextAttributesKey INCLUDE = createTextAttributesKey("SIMPLE_INCLUDE", DefaultLanguageHighlighterColors.CONSTANT);

  static final TextAttributesKey BAD_CHARACTER = createTextAttributesKey("SIMPLE_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER);

  private static final TextAttributesKey[] BAD_CHAR_KEYS = new TextAttributesKey[]{BAD_CHARACTER};
  private static final TextAttributesKey[] KEY_KEYS = new TextAttributesKey[]{KEY};
  private static final TextAttributesKey[] VALUE_KEYS = new TextAttributesKey[]{VALUE};
  private static final TextAttributesKey[] COMMENT_KEYS = new TextAttributesKey[]{COMMENT};
  private static final TextAttributesKey[] INCLUDE_KEYS = new TextAttributesKey[]{INCLUDE};
  private static final TextAttributesKey[] CLASS_NAME_KEYS = new TextAttributesKey[]{CLASS_NAME};
  private static final TextAttributesKey[] EMPTY_KEYS = new TextAttributesKey[0];

  @Override
  public Lexer getHighlightingLexer() {
    return new FlexAdapter(new HXMLLexer((Reader)null));
  }

  @Override
  public TextAttributesKey[] getTokenHighlights(IElementType tokenType) {
    if (tokenType.equals(HXMLTypes.KEY_TOKEN)) {
      return KEY_KEYS;
    }
    else if (tokenType.equals(HXMLTypes.CLASS_NAME)) {
      return CLASS_NAME_KEYS;
    }
    else if (tokenType.equals(HXMLTypes.VALUE_TOKEN)) {
      return VALUE_KEYS;
    }
    else if (tokenType.equals(HXMLTypes.COMMENT)) {
      return COMMENT_KEYS;
    }
    else if (tokenType.equals(TokenType.BAD_CHARACTER)) {
      return BAD_CHAR_KEYS;
    }
    if (tokenType.equals(HXMLTypes.HXML_FILE)) {
      return INCLUDE_KEYS;
    }
    else {
      return EMPTY_KEYS;
    }
  }
}