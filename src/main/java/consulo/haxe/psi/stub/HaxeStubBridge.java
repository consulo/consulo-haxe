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

import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubRegistryExtension;
import consulo.language.ast.IElementType;
import consulo.language.psi.stub.StubSerializer;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Collects the stub serializers/factories upstream registers in {@link HaxeStubRegistryExtension}.
 * Initialized on first use - never from element type constructors, since the registration refers to
 * the element type constants themselves.
 */
public final class HaxeStubBridge implements StubRegistry {
    private static volatile @Nullable HaxeStubBridge ourInstance;

    private final Map<IElementType, StubSerializer<?>> mySerializers = new HashMap<>();
    private final Map<IElementType, StubElementFactory<?, ?>> myFactories = new HashMap<>();

    private HaxeStubBridge() {
    }

    public static HaxeStubBridge get() {
        HaxeStubBridge instance = ourInstance;
        if (instance == null) {
            synchronized (HaxeStubBridge.class) {
                instance = ourInstance;
                if (instance == null) {
                    instance = new HaxeStubBridge();
                    new HaxeStubRegistryExtension().register(instance);
                    ourInstance = instance;
                }
            }
        }
        return instance;
    }

    @Override
    public void registerStubSerializer(IElementType elementType, StubSerializer<?> serializer) {
        mySerializers.put(elementType, serializer);
    }

    @Override
    public void registerStubFactory(IElementType elementType, StubElementFactory<?, ?> factory) {
        myFactories.put(elementType, factory);
    }

    public @Nullable StubSerializer<?> getSerializer(IElementType elementType) {
        return mySerializers.get(elementType);
    }

    public @Nullable StubElementFactory<?, ?> getFactory(IElementType elementType) {
        return myFactories.get(elementType);
    }
}
