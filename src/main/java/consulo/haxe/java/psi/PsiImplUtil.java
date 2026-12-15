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

import consulo.language.psi.PsiElement;

/**
 * Haxe-owned, simplified counterpart of Java PSI PsiImplUtil (consulo-java is not a dependency of the Haxe plugin).
 */
public final class PsiImplUtil {
    private PsiImplUtil() {
    }

    public static boolean hasTypeParameters(PsiTypeParameterListOwner owner) {
        PsiTypeParameterList list = owner.getTypeParameterList();
        return list != null && list.getTypeParameters().length != 0;
    }

    public static PsiTypeParameter[] getTypeParameters(PsiTypeParameterListOwner owner) {
        PsiTypeParameterList list = owner.getTypeParameterList();
        return list == null ? PsiTypeParameter.EMPTY_ARRAY : list.getTypeParameters();
    }

    public static int getParameterIndex(PsiParameter parameter, PsiParameterList parameterList) {
        PsiParameter[] parameters = parameterList.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (parameter.equals(parameters[i])) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isInside(PsiElement element, PsiElement container) {
        for (PsiElement e = element; e != null; e = e.getParent()) {
            if (e == container) {
                return true;
            }
        }
        return false;
    }
}
