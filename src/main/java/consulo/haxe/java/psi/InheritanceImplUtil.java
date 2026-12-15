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

import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Haxe-owned, simplified counterpart of Java PSI InheritanceImplUtil (consulo-java is not a dependency of the Haxe plugin).
 */
public final class InheritanceImplUtil {
    private InheritanceImplUtil() {
    }

    public static boolean isInheritor(PsiClass candidate, PsiClass baseClass, boolean checkDeep) {
        return checkDeep ? isInheritorDeep(candidate, baseClass, null) : contains(candidate.getSupers(), baseClass);
    }

    public static boolean isInheritorDeep(PsiClass candidate, PsiClass baseClass, @Nullable PsiClass classToByPass) {
        return isInheritorDeep(candidate, baseClass, classToByPass, new HashSet<>());
    }

    private static boolean isInheritorDeep(PsiClass candidate, PsiClass baseClass, @Nullable PsiClass classToByPass, Set<PsiClass> visited) {
        if (!visited.add(candidate)) {
            return false;
        }
        for (PsiClass superClass : candidate.getSupers()) {
            if (superClass.equals(classToByPass)) {
                continue;
            }
            if (superClass.equals(baseClass) || isInheritorDeep(superClass, baseClass, classToByPass, visited)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(PsiClass[] classes, PsiClass aClass) {
        for (PsiClass c : classes) {
            if (c.equals(aClass)) {
                return true;
            }
        }
        return false;
    }
}
