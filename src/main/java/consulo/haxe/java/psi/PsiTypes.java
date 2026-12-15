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
 * Haxe-owned, simplified counterpart of Java PSI PsiTypes (consulo-java is not a dependency of the Haxe plugin).
 */
public final class PsiTypes {
    private static final PsiType VOID = new PsiType(PsiAnnotation.EMPTY_ARRAY) {
        @Override
        public String getPresentableText() {
            return "void";
        }

        @Override
        public String getCanonicalText() {
            return "void";
        }

        @Override
        public boolean isValid() {
            return true;
        }

        @Override
        public boolean equalsToText(String text) {
            return "void".equals(text);
        }

        @Override
        public <A> A accept(PsiTypeVisitor<A> visitor) {
            return visitor.visitType(this);
        }

        @Override
        public @Nullable GlobalSearchScope getResolveScope() {
            return null;
        }

        @Override
        public PsiType[] getSuperTypes() {
            return PsiType.EMPTY_ARRAY;
        }
    };

    private PsiTypes() {
    }

    public static PsiType voidType() {
        return VOID;
    }
}
