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
import consulo.language.psi.PsiQualifiedNamedElement;
import consulo.language.psi.PsiTarget;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.ArrayFactory;
import consulo.util.lang.Pair;
import java.util.Collection;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiClass (consulo-java is not a dependency of the Haxe plugin).
 * Only the members upstream intellij-haxe code uses.
 */
public interface PsiClass extends PsiNameIdentifierOwner, PsiModifierListOwner, PsiDocCommentOwner, PsiTypeParameterListOwner, PsiQualifiedNamedElement, PsiTarget, PomRenameableTarget<PsiElement> {
    PsiClass[] EMPTY_ARRAY = new PsiClass[0];
    ArrayFactory<PsiClass> ARRAY_FACTORY = count -> count == 0 ? EMPTY_ARRAY : new PsiClass[count];
    @Nullable String getQualifiedName();
    boolean isInterface();
    boolean isAnnotationType();
    boolean isEnum();
    @Nullable PsiReferenceList getExtendsList();
    @Nullable PsiReferenceList getImplementsList();
    PsiClassType[] getExtendsListTypes();
    PsiClassType[] getImplementsListTypes();
    @Nullable PsiClass getSuperClass();
    PsiClass[] getInterfaces();
    PsiClass[] getSupers();
    PsiClassType[] getSuperTypes();
    PsiField[] getFields();
    PsiMethod[] getMethods();
    PsiMethod[] getConstructors();
    PsiClass[] getInnerClasses();
    PsiClassInitializer[] getInitializers();
    PsiField[] getAllFields();
    PsiMethod[] getAllMethods();
    PsiClass[] getAllInnerClasses();
    @Nullable PsiField findFieldByName(String name, boolean checkBases);
    @Nullable PsiMethod findMethodBySignature(PsiMethod patternMethod, boolean checkBases);
    PsiMethod[] findMethodsBySignature(PsiMethod patternMethod, boolean checkBases);
    PsiMethod[] findMethodsByName(String name, boolean checkBases);
    List<Pair<PsiMethod, PsiSubstitutor>> findMethodsAndTheirSubstitutorsByName(String name, boolean checkBases);
    List<Pair<PsiMethod, PsiSubstitutor>> getAllMethodsAndTheirSubstitutors();
    @Nullable PsiClass findInnerClassByName(String name, boolean checkBases);
    @Nullable PsiElement getLBrace();
    @Nullable PsiElement getRBrace();
    @Nullable PsiIdentifier getNameIdentifier();
    PsiElement getScope();
    boolean isInheritor(PsiClass baseClass, boolean checkDeep);
    boolean isInheritorDeep(PsiClass baseClass, @Nullable PsiClass classToByPass);
    @Nullable PsiClass getContainingClass();
    Collection<HierarchicalMethodSignature> getVisibleSignatures();
    PsiElement setName(String name) throws IncorrectOperationException;
}
