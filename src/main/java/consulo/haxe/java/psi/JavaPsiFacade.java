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

import consulo.haxe.module.extension.HaxeModuleExtension;
import consulo.language.psi.PsiPackage;
import consulo.language.psi.PsiPackageManager;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned, simplified counterpart of Java PSI JavaPsiFacade (consulo-java is not a dependency of the Haxe plugin).
 */
public final class JavaPsiFacade {
    private final Project myProject;

    private JavaPsiFacade(Project project) {
        myProject = project;
    }

    public static JavaPsiFacade getInstance(Project project) {
        return new JavaPsiFacade(project);
    }

    public static PsiElementFactory getElementFactory(Project project) {
        return new PsiElementFactory(project);
    }

    public PsiElementFactory getElementFactory() {
        return new PsiElementFactory(myProject);
    }

    public @Nullable PsiPackage findPackage(String qualifiedName) {
        return PsiPackageManager.getInstance(myProject).findPackage(qualifiedName, HaxeModuleExtension.class);
    }
}
