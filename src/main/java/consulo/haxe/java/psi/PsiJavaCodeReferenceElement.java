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
import consulo.language.psi.PsiQualifiedReferenceElement;
import consulo.util.collection.ArrayFactory;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiJavaCodeReferenceElement (consulo-java is not a dependency of the Haxe plugin).
 * Only the members upstream intellij-haxe code uses.
 */
public interface PsiJavaCodeReferenceElement extends PsiJavaReference, PsiQualifiedReferenceElement {
    PsiJavaCodeReferenceElement[] EMPTY_ARRAY = new PsiJavaCodeReferenceElement[0];
    ArrayFactory<PsiJavaCodeReferenceElement> ARRAY_FACTORY = ArrayFactory.of(PsiJavaCodeReferenceElement[]::new);
    @Nullable PsiElement getReferenceNameElement();
    PsiType[] getTypeParameters();
    boolean isQualified();
    String getQualifiedName();

    default @Nullable PsiReferenceParameterList getParameterList() {
        return null;
    }
}
