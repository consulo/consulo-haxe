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
import consulo.language.psi.PsiCompiledElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.psi.PsiTarget;
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiVariable (consulo-java is not a dependency of the Haxe plugin).
 * Only the members upstream intellij-haxe code uses.
 */
public interface PsiVariable extends PsiModifierListOwner, PsiNameIdentifierOwner, PsiTarget, PomRenameableTarget<PsiElement> {
    PsiType getType();
    @Nullable PsiTypeElement getTypeElement();
    @Nullable PsiExpression getInitializer();
    boolean hasInitializer();
    void normalizeDeclaration() throws IncorrectOperationException;
    @Nullable Object computeConstantValue();
    @Nullable PsiIdentifier getNameIdentifier();
    PsiElement setName(String name) throws IncorrectOperationException;
}
