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

import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;

/**
 * Haxe-owned, simplified counterpart of Java PSI PsiElementFactory (consulo-java is not a dependency of the Haxe plugin).
 */
public final class PsiElementFactory {
    private final Project myProject;

    PsiElementFactory(Project project) {
        myProject = project;
    }

    public PsiClassType createType(PsiClass psiClass) {
        return new PsiImmediateClassType(psiClass, PsiSubstitutor.EMPTY);
    }

    public PsiClassType createType(PsiJavaCodeReferenceElement reference) {
        return new PsiClassReferenceType(reference);
    }

    /**
     * Consulo: Java's dummy holder does not exist here - parses {@code class <name> {}} instead and returns
     * the first element of {@code elementType}.
     */
    public PsiElement createDummyHolder(String name, IElementType elementType, PsiElement context) {
        PsiFile file = PsiFileFactory.getInstance(myProject).createFileFromText("dummy.hx", HaxeLanguage.INSTANCE, "class " + name + " {}");
        PsiElement result = PsiTreeUtil.findFirstParent(file.findElementAt(6), true, e -> e.getNode() != null && e.getNode().getElementType() == elementType);
        return result == null ? file : result;
    }
}
