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

import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiSubstitutor (consulo-java is not a dependency of the Haxe plugin).
 */
public interface PsiSubstitutor {
    PsiSubstitutor EMPTY = EmptySubstitutor.getInstance();

    @Nullable PsiType substitute(PsiTypeParameter typeParameter);

    @Nullable PsiType substitute(@Nullable PsiType type);

    boolean isValid();
}
