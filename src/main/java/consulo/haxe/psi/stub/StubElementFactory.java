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

import consulo.language.ast.ASTNode;
import consulo.language.psi.PsiElement;
import consulo.language.psi.stub.StubElement;
import org.jspecify.annotations.Nullable;

/**
 * Bridge for IntelliJ's {@code com.intellij.psi.stubs.StubElementFactory} used by upstream intellij-haxe.
 * Consulo keeps the classic {@link consulo.language.psi.stub.IStubElementType} API, which
 * {@link com.intellij.plugins.haxe.lang.lexer.HaxeElementType} implements by delegating here.
 */
public interface StubElementFactory<S extends StubElement<?>, P extends PsiElement> {
    P createPsi(S stub);

    @Nullable S createStub(P psi, @Nullable StubElement<?> parentStub);

    default boolean shouldCreateStub(ASTNode node) {
        return true;
    }
}
