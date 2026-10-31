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

import consulo.language.psi.stub.StubBuilder;
import consulo.virtualFileSystem.VirtualFile;

/**
 * Bridge for IntelliJ's {@code com.intellij.psi.stubs.LanguageStubDefinition}; used by
 * {@link com.intellij.plugins.haxe.lang.lexer.HaxeFileElementType}.
 */
public interface LanguageStubDefinition {
    default boolean shouldBuildStubFor(VirtualFile file) {
        return true;
    }

    int getStubVersion();

    StubBuilder getBuilder();
}
