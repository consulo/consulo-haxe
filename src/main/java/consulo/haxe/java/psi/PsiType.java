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
import consulo.util.collection.ArrayFactory;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiType (consulo-java is not a dependency of the Haxe plugin).
 */
public abstract class PsiType implements PsiAnnotationOwner {
    public static final PsiType[] EMPTY_ARRAY = new PsiType[0];
    public static final ArrayFactory<PsiType> ARRAY_FACTORY = count -> count == 0 ? EMPTY_ARRAY : new PsiType[count];

    private final PsiAnnotation[] myAnnotations;

    protected PsiType(PsiAnnotation[] annotations) {
        myAnnotations = annotations;
    }

    public PsiArrayType createArrayType() {
        return new PsiArrayType(this);
    }

    public abstract String getPresentableText();

    public String getPresentableText(boolean annotated) {
        return getPresentableText();
    }

    public abstract String getCanonicalText();

    public String getCanonicalText(boolean annotated) {
        return getCanonicalText();
    }

    public String getInternalCanonicalText() {
        return getCanonicalText();
    }

    public abstract boolean isValid();

    public boolean isAssignableFrom(PsiType type) {
        return equals(type);
    }

    public boolean isConvertibleFrom(PsiType type) {
        return isAssignableFrom(type);
    }

    public abstract boolean equalsToText(String text);

    public abstract <A> A accept(PsiTypeVisitor<A> visitor);

    public abstract @Nullable GlobalSearchScope getResolveScope();

    public abstract PsiType[] getSuperTypes();

    @Override
    public PsiAnnotation[] getAnnotations() {
        return myAnnotations;
    }

    @Override
    public @Nullable PsiAnnotation findAnnotation(String qualifiedName) {
        for (PsiAnnotation annotation : myAnnotations) {
            if (qualifiedName.equals(annotation.getQualifiedName())) {
                return annotation;
            }
        }
        return null;
    }

    @Override
    public PsiAnnotation addAnnotation(String qualifiedName) {
        throw new UnsupportedOperationException();
    }

    @Override
    public PsiAnnotation[] getApplicableAnnotations() {
        return getAnnotations();
    }

    @Override
    public String toString() {
        return "PsiType:" + getPresentableText();
    }
}
