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

import com.intellij.plugins.haxe.lang.psi.impl.HaxeInactiveBody;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.ast.IElementType;
import consulo.language.ast.ILazyParseableElementType;
import consulo.language.impl.ast.ASTLazyFactory;
import consulo.language.impl.ast.LazyParseableElement;
import org.jspecify.annotations.Nullable;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.DOC_COMMENT;
import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.PPBODY;

/**
 * Consulo: the lazy part of upstream's {@link HaxeAstFactory}.
 */
@ExtensionImpl
public class HaxeAstLazyFactory implements ASTLazyFactory {
  @Override
  public boolean test(IElementType type) {
    return type == DOC_COMMENT || type == PPBODY;
  }

  @Override
  public LazyParseableElement createLazy(ILazyParseableElementType type, @Nullable CharSequence text) {
    if (type == DOC_COMMENT) {
      return new HaxePsiDocCommentImpl(type, text);
    }
    return new HaxeInactiveBody(type, text);
  }
}
