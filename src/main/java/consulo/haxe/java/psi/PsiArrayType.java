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

import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiArrayType (consulo-java is not a dependency of the Haxe plugin).
 */
public class PsiArrayType extends PsiType {
    private final PsiType myComponentType;

    public PsiArrayType(PsiType componentType) {
        super(PsiAnnotation.EMPTY_ARRAY);
        myComponentType = componentType;
    }

    public PsiType getComponentType() {
        return myComponentType;
    }

    @Override
    public String getPresentableText() {
        return myComponentType.getPresentableText() + "[]";
    }

    @Override
    public String getCanonicalText() {
        return myComponentType.getCanonicalText() + "[]";
    }

    @Override
    public boolean isValid() {
        return myComponentType.isValid();
    }

    @Override
    public boolean equalsToText(String text) {
        return text.endsWith("[]") && myComponentType.equalsToText(text.substring(0, text.length() - 2));
    }

    @Override
    public <A> A accept(PsiTypeVisitor<A> visitor) {
        return visitor.visitArrayType(this);
    }

    @Override
    public @Nullable GlobalSearchScope getResolveScope() {
        return myComponentType.getResolveScope();
    }

    @Override
    public PsiType[] getSuperTypes() {
        return PsiType.EMPTY_ARRAY;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PsiArrayType that && myComponentType.equals(that.myComponentType);
    }

    @Override
    public int hashCode() {
        return myComponentType.hashCode() * 3;
    }
}
