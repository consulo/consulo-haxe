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

import consulo.project.Project;

/**
 * Haxe-owned, simplified counterpart of Java PSI PsiNameHelper (consulo-java is not a dependency of the Haxe plugin).
 */
public final class PsiNameHelper {
    private static final PsiNameHelper INSTANCE = new PsiNameHelper();

    private PsiNameHelper() {
    }

    public static PsiNameHelper getInstance(Project project) {
        return INSTANCE;
    }

    public boolean isIdentifier(String text) {
        if (text.isEmpty() || !Character.isJavaIdentifierStart(text.charAt(0))) {
            return false;
        }
        for (int i = 1; i < text.length(); i++) {
            if (!Character.isJavaIdentifierPart(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public boolean isQualifiedName(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (String part : text.split("\\.", -1)) {
            if (!isIdentifier(part)) {
                return false;
            }
        }
        return true;
    }

    public static void appendAnnotations(StringBuilder sb, PsiAnnotation[] annotations, boolean canonical) {
        for (PsiAnnotation annotation : annotations) {
            String name = annotation.getQualifiedName();
            if (name != null) {
                sb.append('@').append(name).append(' ');
            }
        }
    }
}
