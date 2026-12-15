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
 * Haxe-owned subset of Java PSI PsiImmediateClassType (consulo-java is not a dependency of the Haxe plugin).
 */
public class PsiImmediateClassType extends PsiClassType {
    private final PsiClass myClass;
    private final PsiSubstitutor mySubstitutor;

    public PsiImmediateClassType(PsiClass psiClass, PsiSubstitutor substitutor) {
        super(PsiAnnotation.EMPTY_ARRAY);
        myClass = psiClass;
        mySubstitutor = substitutor;
    }

    public PsiSubstitutor getSubstitutor() {
        return mySubstitutor;
    }

    @Override
    public PsiClass resolve() {
        return myClass;
    }

    @Override
    public @Nullable String getClassName() {
        return myClass.getName();
    }

    @Override
    public PsiType[] getParameters() {
        return PsiType.EMPTY_ARRAY;
    }

    @Override
    public String getPresentableText() {
        String name = myClass.getName();
        return name == null ? "" : name;
    }

    @Override
    public String getCanonicalText() {
        String name = myClass.getQualifiedName();
        return name == null ? getPresentableText() : name;
    }

    @Override
    public boolean isValid() {
        return myClass.isValid();
    }

    @Override
    public @Nullable GlobalSearchScope getResolveScope() {
        return myClass.getResolveScope();
    }

    @Override
    public PsiType[] getSuperTypes() {
        return myClass.getSuperTypes();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PsiImmediateClassType that && myClass.equals(that.myClass);
    }

    @Override
    public int hashCode() {
        return myClass.hashCode();
    }
}
