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

import consulo.language.psi.PsiElement;
import consulo.language.psi.ResolveResult;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI JavaResolveResult (consulo-java is not a dependency of the Haxe plugin).
 */
public interface JavaResolveResult extends ResolveResult {
    JavaResolveResult[] EMPTY_ARRAY = new JavaResolveResult[0];

    JavaResolveResult EMPTY = new JavaResolveResult() {
        @Override
        public @Nullable PsiElement getElement() {
            return null;
        }

        @Override
        public PsiSubstitutor getSubstitutor() {
            return PsiSubstitutor.EMPTY;
        }

        @Override
        public boolean isValidResult() {
            return false;
        }

        @Override
        public boolean isAccessible() {
            return false;
        }

        @Override
        public boolean isStaticsScopeCorrect() {
            return false;
        }
    };

    PsiSubstitutor getSubstitutor();

    boolean isAccessible();

    boolean isStaticsScopeCorrect();

    default @Nullable PsiElement getCurrentFileResolveScope() {
        return null;
    }

    default boolean isPackagePrefixPackageReference() {
        return false;
    }
}
