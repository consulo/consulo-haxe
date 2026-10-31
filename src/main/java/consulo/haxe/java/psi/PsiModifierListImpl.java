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
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiModifierListImpl (consulo-java is not a dependency of the Haxe plugin).
 */
public abstract class PsiModifierListImpl extends ASTWrapperPsiElement implements PsiModifierList {
    public PsiModifierListImpl(ASTNode node) {
        super(node);
    }

    @Override
    public void setModifierProperty(String name, boolean value) throws IncorrectOperationException {
        throw new IncorrectOperationException("Not supported");
    }

    @Override
    public void checkSetModifierProperty(String name, boolean value) throws IncorrectOperationException {
        throw new IncorrectOperationException("Not supported");
    }

    @Override
    public PsiAnnotation[] getAnnotations() {
        return PsiAnnotation.EMPTY_ARRAY;
    }

    @Override
    public PsiAnnotation[] getApplicableAnnotations() {
        return getAnnotations();
    }

    @Override
    public @Nullable PsiAnnotation findAnnotation(String qualifiedName) {
        return null;
    }

    @Override
    public PsiAnnotation addAnnotation(String qualifiedName) {
        throw new UnsupportedOperationException();
    }
}
