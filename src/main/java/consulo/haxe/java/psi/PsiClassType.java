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

import consulo.util.collection.ArrayFactory;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiClassType (consulo-java is not a dependency of the Haxe plugin).
 */
public abstract class PsiClassType extends PsiType {
    public static final PsiClassType[] EMPTY_ARRAY = new PsiClassType[0];
    public static final ArrayFactory<PsiClassType> ARRAY_FACTORY = count -> count == 0 ? EMPTY_ARRAY : new PsiClassType[count];

    protected PsiClassType(PsiAnnotation[] annotations) {
        super(annotations);
    }

    public abstract @Nullable PsiClass resolve();

    public abstract @Nullable String getClassName();

    public abstract PsiType[] getParameters();

    public int getParameterCount() {
        return getParameters().length;
    }

    public boolean hasParameters() {
        return getParameterCount() > 0;
    }

    @Override
    public <A> A accept(PsiTypeVisitor<A> visitor) {
        return visitor.visitClassType(this);
    }

    @Override
    public boolean equalsToText(String text) {
        return text.equals(getCanonicalText());
    }
}
