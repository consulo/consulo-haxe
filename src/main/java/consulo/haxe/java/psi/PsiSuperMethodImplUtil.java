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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Haxe-owned, simplified counterpart of Java PSI PsiSuperMethodImplUtil (consulo-java is not a dependency of the Haxe plugin).
 */
public final class PsiSuperMethodImplUtil {
    private PsiSuperMethodImplUtil() {
    }

    public static Collection<HierarchicalMethodSignature> getVisibleSignatures(PsiClass psiClass) {
        List<HierarchicalMethodSignature> result = new ArrayList<>();
        for (PsiMethod method : PsiClassImplUtil.getAllMethods(psiClass)) {
            result.add(getHierarchicalMethodSignature(method));
        }
        return result;
    }

    public static HierarchicalMethodSignature getHierarchicalMethodSignature(PsiMethod method) {
        return new Impl(method);
    }

    private static final class Impl extends MethodSignatureBackedByPsiMethod implements HierarchicalMethodSignature {
        private Impl(PsiMethod method) {
            super(method, PsiSubstitutor.EMPTY);
        }

        @Override
        public List<HierarchicalMethodSignature> getSuperSignatures() {
            List<HierarchicalMethodSignature> result = new ArrayList<>();
            for (PsiMethod superMethod : getMethod().findSuperMethods()) {
                result.add(new Impl(superMethod));
            }
            return result;
        }
    }
}
