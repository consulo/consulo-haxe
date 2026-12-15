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

import consulo.language.pom.PomRenameableTarget;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.psi.PsiTarget;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.ArrayFactory;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiMethod (consulo-java is not a dependency of the Haxe plugin).
 * Only the members upstream intellij-haxe code uses.
 */
public interface PsiMethod extends PsiMember, PsiNameIdentifierOwner, PsiModifierListOwner, PsiDocCommentOwner, PsiTypeParameterListOwner, PomRenameableTarget<PsiElement>, PsiTarget, PsiParameterListOwner {
    PsiMethod[] EMPTY_ARRAY = new PsiMethod[0];
    ArrayFactory<PsiMethod> ARRAY_FACTORY = count -> count == 0 ? EMPTY_ARRAY : new PsiMethod[count];
    @Nullable PsiType getReturnType();
    @Nullable PsiTypeElement getReturnTypeElement();
    PsiParameterList getParameterList();
    PsiReferenceList getThrowsList();
    @Nullable PsiCodeBlock getBody();
    boolean isConstructor();
    boolean isVarArgs();
    MethodSignature getSignature(PsiSubstitutor substitutor);
    @Nullable PsiIdentifier getNameIdentifier();
    PsiMethod[] findSuperMethods();
    PsiMethod[] findSuperMethods(boolean checkAccess);
    PsiMethod[] findSuperMethods(PsiClass parentClass);
    @Nullable PsiMethod findDeepestSuperMethod();
    PsiMethod[] findDeepestSuperMethods();
    PsiModifierList getModifierList();
    String getName();
    PsiElement setName(String name) throws IncorrectOperationException;
    HierarchicalMethodSignature getHierarchicalMethodSignature();

    default boolean hasParameters() {
        return !getParameterList().isEmpty();
    }

    default java.util.List<MethodSignatureBackedByPsiMethod> findSuperMethodSignaturesIncludingStatic(boolean checkAccess) {
        return java.util.List.of();
    }
}
