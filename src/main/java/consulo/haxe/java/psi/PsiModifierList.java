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

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiModifierList (consulo-java is not a dependency of the Haxe plugin).
 * Only the members upstream intellij-haxe code uses.
 */
public interface PsiModifierList extends PsiElement, PsiAnnotationOwner {
    boolean hasModifierProperty(@PsiModifier.ModifierConstant String name);
    boolean hasExplicitModifier(@PsiModifier.ModifierConstant String name);
    void setModifierProperty(@PsiModifier.ModifierConstant String name, boolean value) throws IncorrectOperationException;
    void checkSetModifierProperty(@PsiModifier.ModifierConstant String name, boolean value) throws IncorrectOperationException;
}
