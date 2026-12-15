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
import consulo.language.psi.PsiElement;
import consulo.language.util.IncorrectOperationException;
import consulo.util.lang.Pair;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * Haxe-owned subset of Java PSI PsiTypeParameterImpl (consulo-java is not a dependency of the Haxe plugin).
 * Every PsiClass member answers "nothing"; subclasses override what they support.
 */
public abstract class PsiTypeParameterImpl extends ASTWrapperPsiElement implements PsiTypeParameter {
    public PsiTypeParameterImpl(ASTNode node) {
        super(node);
    }

    @Override
    public @Nullable String getQualifiedName() {
        return null;
    }

    @Override
    public boolean isInterface() {
        return false;
    }

    @Override
    public boolean isAnnotationType() {
        return false;
    }

    @Override
    public boolean isEnum() {
        return false;
    }

    @Override
    public @Nullable PsiReferenceList getExtendsList() {
        return null;
    }

    @Override
    public @Nullable PsiReferenceList getImplementsList() {
        return null;
    }

    @Override
    public PsiClassType[] getExtendsListTypes() {
        return PsiClassType.EMPTY_ARRAY;
    }

    @Override
    public PsiClassType[] getImplementsListTypes() {
        return PsiClassType.EMPTY_ARRAY;
    }

    @Override
    public @Nullable PsiClass getSuperClass() {
        return null;
    }

    @Override
    public PsiClass[] getInterfaces() {
        return PsiClass.EMPTY_ARRAY;
    }

    @Override
    public PsiClass[] getSupers() {
        return PsiClass.EMPTY_ARRAY;
    }

    @Override
    public PsiClassType[] getSuperTypes() {
        return PsiClassType.EMPTY_ARRAY;
    }

    @Override
    public PsiField[] getFields() {
        return PsiField.EMPTY_ARRAY;
    }

    @Override
    public PsiMethod[] getMethods() {
        return PsiMethod.EMPTY_ARRAY;
    }

    @Override
    public PsiMethod[] getConstructors() {
        return PsiMethod.EMPTY_ARRAY;
    }

    @Override
    public PsiClass[] getInnerClasses() {
        return PsiClass.EMPTY_ARRAY;
    }

    @Override
    public PsiClassInitializer[] getInitializers() {
        return PsiClassInitializer.EMPTY_ARRAY;
    }

    @Override
    public PsiField[] getAllFields() {
        return PsiField.EMPTY_ARRAY;
    }

    @Override
    public PsiMethod[] getAllMethods() {
        return PsiMethod.EMPTY_ARRAY;
    }

    @Override
    public PsiClass[] getAllInnerClasses() {
        return PsiClass.EMPTY_ARRAY;
    }

    @Override
    public @Nullable PsiField findFieldByName(String name, boolean checkBases) {
        return null;
    }

    @Override
    public @Nullable PsiMethod findMethodBySignature(PsiMethod patternMethod, boolean checkBases) {
        return null;
    }

    @Override
    public PsiMethod[] findMethodsBySignature(PsiMethod patternMethod, boolean checkBases) {
        return PsiMethod.EMPTY_ARRAY;
    }

    @Override
    public PsiMethod[] findMethodsByName(String name, boolean checkBases) {
        return PsiMethod.EMPTY_ARRAY;
    }

    @Override
    public List<Pair<PsiMethod, PsiSubstitutor>> findMethodsAndTheirSubstitutorsByName(String name, boolean checkBases) {
        return java.util.List.of();
    }

    @Override
    public List<Pair<PsiMethod, PsiSubstitutor>> getAllMethodsAndTheirSubstitutors() {
        return java.util.List.of();
    }

    @Override
    public @Nullable PsiClass findInnerClassByName(String name, boolean checkBases) {
        return null;
    }

    @Override
    public @Nullable PsiElement getLBrace() {
        return null;
    }

    @Override
    public @Nullable PsiElement getRBrace() {
        return null;
    }

    @Override
    public PsiElement getScope() {
        return this;
    }

    @Override
    public boolean isInheritor(PsiClass baseClass, boolean checkDeep) {
        return false;
    }

    @Override
    public boolean isInheritorDeep(PsiClass baseClass, @Nullable PsiClass classToByPass) {
        return false;
    }

    @Override
    public @Nullable PsiClass getContainingClass() {
        return null;
    }

    @Override
    public Collection<HierarchicalMethodSignature> getVisibleSignatures() {
        return java.util.List.of();
    }

    @Override
    public @Nullable PsiTypeParameterListOwner getOwner() {
        return null;
    }

    @Override
    public int getIndex() {
        return 0;
    }

    @Override
    public PsiElement setName(String name) throws IncorrectOperationException {
        throw new IncorrectOperationException();
    }

    @Override
    public @Nullable PsiModifierList getModifierList() {
        return null;
    }

    @Override
    public boolean hasModifierProperty(String name) {
        return false;
    }

    @Override
    public boolean hasTypeParameters() {
        return false;
    }

    @Override
    public @Nullable PsiTypeParameterList getTypeParameterList() {
        return null;
    }

    @Override
    public PsiTypeParameter[] getTypeParameters() {
        return PsiTypeParameter.EMPTY_ARRAY;
    }

    @Override
    public boolean isDeprecated() {
        return false;
    }

    @Override
    public PsiAnnotation[] getAnnotations() {
        return PsiAnnotation.EMPTY_ARRAY;
    }

    @Override
    public PsiAnnotation[] getApplicableAnnotations() {
        return PsiAnnotation.EMPTY_ARRAY;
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
