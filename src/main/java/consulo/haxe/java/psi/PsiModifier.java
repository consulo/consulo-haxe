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

import org.intellij.lang.annotations.MagicConstant;
import org.jspecify.annotations.Nullable;

/**
 * Haxe-owned subset of Java PSI PsiModifier (consulo-java is not a dependency of the Haxe plugin).
 * Only the members upstream intellij-haxe code uses.
 */
public interface PsiModifier {
    String PUBLIC = "public";
    String PROTECTED = "protected";
    String PRIVATE = "private";
    String PACKAGE_LOCAL = "packageLocal";
    String STATIC = "static";
    String ABSTRACT = "abstract";
    String FINAL = "final";
    String NATIVE = "native";
    String SYNCHRONIZED = "synchronized";
    String STRICTFP = "strictfp";
    String TRANSIENT = "transient";
    String VOLATILE = "volatile";
    String DEFAULT = "default";
    String OPEN = "open";
    String TRANSITIVE = "transitive";
    String SEALED = "sealed";
    String NON_SEALED = "non-sealed";

    String[] MODIFIERS = {
        PUBLIC, PROTECTED, PRIVATE, STATIC, ABSTRACT, FINAL, NATIVE, SYNCHRONIZED, STRICTFP, TRANSIENT, VOLATILE, DEFAULT, OPEN, TRANSITIVE, SEALED, NON_SEALED
    };

    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.SOURCE)
    @java.lang.annotation.Target({java.lang.annotation.ElementType.PARAMETER, java.lang.annotation.ElementType.METHOD, java.lang.annotation.ElementType.TYPE_USE})
    @interface ModifierConstant {
    }
}
