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

import consulo.util.lang.Pair;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Haxe-owned, simplified counterpart of Java PSI PsiClassImplUtil (consulo-java is not a dependency of the Haxe plugin).
 */
public final class PsiClassImplUtil {
    public enum MemberType {
        CLASS,
        FIELD,
        METHOD
    }

    private PsiClassImplUtil() {
    }

    public static PsiClass[] getSupers(PsiClass psiClass) {
        List<PsiClass> result = new ArrayList<>();
        for (PsiClassType type : getSuperTypes(psiClass)) {
            PsiClass resolved = type.resolve();
            if (resolved != null && !resolved.equals(psiClass)) {
                result.add(resolved);
            }
        }
        return result.toArray(PsiClass.EMPTY_ARRAY);
    }

    public static PsiClassType[] getSuperTypes(PsiClass psiClass) {
        List<PsiClassType> result = new ArrayList<>();
        addAll(result, psiClass.getExtendsListTypes());
        addAll(result, psiClass.getImplementsListTypes());
        return result.toArray(PsiClassType.EMPTY_ARRAY);
    }

    public static @Nullable PsiClass getSuperClass(PsiClass psiClass) {
        if (psiClass.isInterface()) {
            return null;
        }
        for (PsiClassType type : psiClass.getExtendsListTypes()) {
            PsiClass resolved = type.resolve();
            if (resolved != null && !resolved.isInterface()) {
                return resolved;
            }
        }
        return null;
    }

    public static PsiClass[] getInterfaces(PsiClass psiClass) {
        List<PsiClass> result = new ArrayList<>();
        PsiClassType[] types = psiClass.isInterface() ? psiClass.getExtendsListTypes() : psiClass.getImplementsListTypes();
        for (PsiClassType type : types) {
            PsiClass resolved = type.resolve();
            if (resolved != null) {
                result.add(resolved);
            }
        }
        return result.toArray(PsiClass.EMPTY_ARRAY);
    }

    public static PsiField[] getAllFields(PsiClass psiClass) {
        List<PsiField> result = new ArrayList<>();
        for (PsiClass c : withSupers(psiClass)) {
            addAll(result, c.getFields());
        }
        return result.toArray(PsiField.EMPTY_ARRAY);
    }

    public static PsiMethod[] getAllMethods(PsiClass psiClass) {
        List<PsiMethod> result = new ArrayList<>();
        for (PsiClass c : withSupers(psiClass)) {
            addAll(result, c.getMethods());
        }
        return result.toArray(PsiMethod.EMPTY_ARRAY);
    }

    public static @Nullable PsiField findFieldByName(PsiClass psiClass, String name, boolean checkBases) {
        for (PsiField field : checkBases ? getAllFields(psiClass) : psiClass.getFields()) {
            if (name.equals(field.getName())) {
                return field;
            }
        }
        return null;
    }

    public static PsiMethod[] findMethodsByName(PsiClass psiClass, String name, boolean checkBases) {
        List<PsiMethod> result = new ArrayList<>();
        for (PsiMethod method : checkBases ? getAllMethods(psiClass) : psiClass.getMethods()) {
            if (name.equals(method.getName())) {
                result.add(method);
            }
        }
        return result.toArray(PsiMethod.EMPTY_ARRAY);
    }

    public static @Nullable PsiMethod findMethodBySignature(PsiClass psiClass, PsiMethod patternMethod, boolean checkBases) {
        PsiMethod[] methods = findMethodsBySignature(psiClass, patternMethod, checkBases);
        return methods.length == 0 ? null : methods[0];
    }

    public static PsiMethod[] findMethodsBySignature(PsiClass psiClass, PsiMethod patternMethod, boolean checkBases) {
        List<PsiMethod> result = new ArrayList<>();
        int count = patternMethod.getParameterList().getParametersCount();
        for (PsiMethod method : findMethodsByName(psiClass, patternMethod.getName(), checkBases)) {
            if (method.getParameterList().getParametersCount() == count) {
                result.add(method);
            }
        }
        return result.toArray(PsiMethod.EMPTY_ARRAY);
    }

    @SuppressWarnings("unchecked")
    public static <T> List<Pair<T, PsiSubstitutor>> getAllWithSubstitutorsByMap(PsiClass psiClass, MemberType type) {
        List<Pair<T, PsiSubstitutor>> result = new ArrayList<>();
        Object[] members = switch (type) {
            case METHOD -> getAllMethods(psiClass);
            case FIELD -> getAllFields(psiClass);
            case CLASS -> psiClass.getAllInnerClasses();
        };
        for (Object member : members) {
            result.add(Pair.create((T)member, PsiSubstitutor.EMPTY));
        }
        return result;
    }

    public static List<Pair<PsiMethod, PsiSubstitutor>> findMethodsAndTheirSubstitutorsByName(PsiClass psiClass, String name, boolean checkBases) {
        List<Pair<PsiMethod, PsiSubstitutor>> result = new ArrayList<>();
        for (PsiMethod method : findMethodsByName(psiClass, name, checkBases)) {
            result.add(Pair.create(method, PsiSubstitutor.EMPTY));
        }
        return result;
    }

    private static Set<PsiClass> withSupers(PsiClass psiClass) {
        Set<PsiClass> result = new LinkedHashSet<>();
        collect(psiClass, result);
        return result;
    }

    private static void collect(PsiClass psiClass, Set<PsiClass> result) {
        if (!result.add(psiClass)) {
            return;
        }
        for (PsiClass superClass : getSupers(psiClass)) {
            collect(superClass, result);
        }
    }

    private static <T> void addAll(List<T> list, T[] items) {
        for (T item : items) {
            list.add(item);
        }
    }
}
