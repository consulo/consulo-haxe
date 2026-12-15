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
package consulo.haxe.java.psi;

import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.ast.IElementType;
import consulo.language.impl.psi.LazyParseablePsiElement;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiDocCommentImpl (consulo-java is not a dependency of the Haxe plugin).
 */
public class PsiDocCommentImpl extends LazyParseablePsiElement implements PsiDocComment {
    public static final IElementType DOC_COMMENT = new IElementType("HAXE_JAVA_DOC_COMMENT", HaxeLanguage.INSTANCE);

    public PsiDocCommentImpl(@Nullable CharSequence buffer) {
        super(DOC_COMMENT, buffer);
    }

    @Override
    public IElementType getTokenType() {
        return getElementType();
    }

    @Override
    public @Nullable PsiDocCommentOwner getOwner() {
        return null;
    }

    @Override
    public PsiDocTag[] getTags() {
        return PsiDocTag.EMPTY_ARRAY;
    }

    @Override
    public @Nullable PsiDocTag findTagByName(String name) {
        return null;
    }

    @Override
    public PsiDocTag[] findTagsByName(String name) {
        return PsiDocTag.EMPTY_ARRAY;
    }
}
