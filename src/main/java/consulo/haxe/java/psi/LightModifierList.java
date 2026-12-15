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

import consulo.language.Language;
import consulo.language.impl.psi.LightElement;
import consulo.language.psi.PsiManager;
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Haxe-owned subset of Java PSI LightModifierList (consulo-java is not a dependency of the Haxe plugin).
 */
public class LightModifierList extends LightElement implements PsiModifierList {
    private final Set<String> myModifiers;

    public LightModifierList(PsiManager manager, Language language, String... modifiers) {
        super(manager, language);
        myModifiers = new LinkedHashSet<>();
        Collections.addAll(myModifiers, modifiers);
    }

    public void addModifier(String modifier) {
        myModifiers.add(modifier);
    }

    public String[] getModifiers() {
        return myModifiers.toArray(new String[0]);
    }

    @Override
    public boolean hasModifierProperty(String name) {
        return myModifiers.contains(name);
    }

    @Override
    public boolean hasExplicitModifier(String name) {
        return myModifiers.contains(name);
    }

    @Override
    public void setModifierProperty(String name, boolean value) throws IncorrectOperationException {
        throw new IncorrectOperationException();
    }

    @Override
    public void checkSetModifierProperty(String name, boolean value) throws IncorrectOperationException {
        throw new IncorrectOperationException();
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
        throw new IncorrectOperationException();
    }

    @Override
    public String toString() {
        return "PsiModifierList";
    }
}
