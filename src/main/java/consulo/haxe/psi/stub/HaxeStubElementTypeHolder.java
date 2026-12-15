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
package consulo.haxe.psi.stub;

import com.intellij.plugins.haxe.lang.lexer.HaxeDocTokenTypes;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.ast.IElementType;
import consulo.language.psi.stub.ObjectStubSerializerProvider;
import consulo.language.psi.stub.StubElementTypeHolder;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Makes sure the Haxe element types ({@link HaxeTokenTypes}, {@link HaxeTokenTypeSets}, {@link HaxeDocTokenTypes})
 * are created before stub index initialization.
 * <p>
 * Not every field of {@link HaxeTokenTypes} is a stub type ({@code EMBEDDED_META} is a
 * {@link com.intellij.plugins.haxe.lang.lexer.HaxeEmbeddedElementType}), so the fields are not handed
 * to {@code allFromStaticFields}, which casts each one. Without an external id prefix the stub types
 * register themselves when created and the returned list is not used - loading the interface is enough.
 */
@ExtensionImpl
public class HaxeStubElementTypeHolder extends StubElementTypeHolder<HaxeTokenTypes> {
    @Override
    public @Nullable String getExternalIdPrefix() {
        return null;
    }

    @Override
    public List<ObjectStubSerializerProvider> loadSerializers() {
        // touching a field initializes its interface, which creates the element types declared there:
        // every HaxeElementType is a stub type, the hand-written token sets included
        List<IElementType> touched = List.of(
            HaxeTokenTypes.ABSTRACT_BODY,
            HaxeTokenTypeSets.CONDITIONAL_ERROR,
            HaxeDocTokenTypes.DOC_START
        );
        return List.of();
    }
}
