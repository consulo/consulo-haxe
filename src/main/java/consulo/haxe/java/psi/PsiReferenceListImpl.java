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

import consulo.language.ast.ASTNode;
import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.psi.util.PsiTreeUtil;

/**
 * Haxe-owned subset of Java PSI PsiReferenceListImpl (consulo-java is not a dependency of the Haxe plugin).
 */
public abstract class PsiReferenceListImpl extends ASTWrapperPsiElement implements PsiReferenceList {
    public PsiReferenceListImpl(ASTNode node) {
        super(node);
    }

    @Override
    public PsiJavaCodeReferenceElement[] getReferenceElements() {
        return PsiTreeUtil.getChildrenOfType(this, PsiJavaCodeReferenceElement.class) instanceof PsiJavaCodeReferenceElement[] elements
            ? elements : PsiJavaCodeReferenceElement.EMPTY_ARRAY;
    }
}
