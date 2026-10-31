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

import consulo.language.psi.stub.IndexSink;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.stub.StubInputStream;
import consulo.language.psi.stub.StubOutputStream;
import consulo.language.psi.stub.StubSerializer;
import org.jspecify.annotations.Nullable;

/**
 * Bridge for IntelliJ's {@code com.intellij.psi.stubs.EmptyStubSerializer}: a stub with no data of its own.
 */
public interface EmptyStubSerializer<T extends StubElement<?>> extends StubSerializer<T> {
    T instantiate(@Nullable StubElement<?> parentStub);

    @Override
    default void serialize(T stub, StubOutputStream dataStream) {
    }

    @Override
    default T deserialize(StubInputStream dataStream, @Nullable StubElement parentStub) {
        return instantiate(parentStub);
    }

    @Override
    default void indexStub(T stub, IndexSink sink) {
    }
}
