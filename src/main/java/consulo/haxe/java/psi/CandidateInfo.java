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
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI CandidateInfo (consulo-java is not a dependency of the Haxe plugin).
 */
public class CandidateInfo implements JavaResolveResult {
    private final @Nullable PsiElement myCandidate;
    private final PsiSubstitutor mySubstitutor;

    public CandidateInfo(@Nullable PsiElement candidate, PsiSubstitutor substitutor) {
        myCandidate = candidate;
        mySubstitutor = substitutor;
    }

    @Override
    public @Nullable PsiElement getElement() {
        return myCandidate;
    }

    @Override
    public PsiSubstitutor getSubstitutor() {
        return mySubstitutor;
    }

    @Override
    public boolean isValidResult() {
        return myCandidate != null && myCandidate.isValid();
    }

    @Override
    public boolean isAccessible() {
        return true;
    }

    @Override
    public boolean isStaticsScopeCorrect() {
        return true;
    }
}
