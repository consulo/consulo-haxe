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
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned, simplified counterpart of Java PSI PsiClassReferenceType (consulo-java is not a dependency of the Haxe plugin).
 */
public class PsiClassReferenceType extends PsiClassType {
    private final PsiJavaCodeReferenceElement myReference;

    public PsiClassReferenceType(PsiJavaCodeReferenceElement reference) {
        super(PsiAnnotation.EMPTY_ARRAY);
        myReference = reference;
    }

    public PsiJavaCodeReferenceElement getReference() {
        return myReference;
    }

    @Override
    public @Nullable PsiClass resolve() {
        PsiElement resolved = myReference.resolve();
        return resolved instanceof PsiClass psiClass ? psiClass : null;
    }

    @Override
    public @Nullable String getClassName() {
        return myReference.getReferenceName();
    }

    @Override
    public PsiType[] getParameters() {
        return myReference.getTypeParameters();
    }

    @Override
    public String getPresentableText() {
        String name = myReference.getReferenceName();
        return name == null ? myReference.getElement().getText() : name;
    }

    @Override
    public String getCanonicalText() {
        PsiClass resolved = resolve();
        String name = resolved == null ? null : resolved.getQualifiedName();
        return name == null ? myReference.getElement().getText() : name;
    }

    @Override
    public boolean isValid() {
        return myReference.getElement().isValid();
    }

    @Override
    public @Nullable GlobalSearchScope getResolveScope() {
        return myReference.getElement().getResolveScope();
    }

    @Override
    public PsiType[] getSuperTypes() {
        PsiClass resolved = resolve();
        return resolved == null ? PsiType.EMPTY_ARRAY : resolved.getSuperTypes();
    }
}
