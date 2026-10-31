/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017-2020 Eric Bishton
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

import consulo.annotation.component.ExtensionImpl;
import consulo.language.impl.ast.ASTLazyFactory;
import consulo.language.impl.ast.ASTLeafFactory;
import consulo.language.version.LanguageVersion;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeInactiveBody;
import com.intellij.plugins.haxe.lang.psi.impl.HaxePsiTokenImpl;
import consulo.language.impl.ast.LazyParseableElement;
import consulo.language.impl.ast.LeafElement;
import consulo.language.impl.psi.PsiCommentImpl;
import consulo.language.ast.IElementType;
import consulo.language.ast.ILazyParseableElementType;
import org.jspecify.annotations.Nullable;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.DOC_COMMENT;
import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.PPBODY;

/**
 * Created by ebishton on 10/24/14.
 */
/**
 * Consulo: ASTFactory is split into the ASTLeafFactory / ASTLazyFactory extensions.
 */
@ExtensionImpl
public class HaxeAstFactory implements ASTLeafFactory {

  @Override
  public boolean test(IElementType type) {
    return type.getLanguage() == HaxeLanguage.INSTANCE;
  }

  @ExtensionImpl
  public static class Lazy implements ASTLazyFactory {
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

  @Override
  public LeafElement createLeaf(IElementType type, LanguageVersion languageVersion, CharSequence text) {
    // DOC_COMMENT never lands here: it is a lazy parseable type, built via createLazy
    if (HaxeTokenTypeSets.COMMENTS.contains(type) && !typeIsMeta(type)) {
      return new PsiCommentImpl(type, text);
    }

    return new HaxePsiTokenImpl(type, text);
  }

  private boolean typeIsMeta(IElementType type) {
    return type == HaxeTokenTypes.EMBEDDED_META;
  }
}
