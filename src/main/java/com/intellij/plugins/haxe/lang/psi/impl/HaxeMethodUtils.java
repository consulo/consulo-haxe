/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiMethod;
import consulo.haxe.java.psi.PsiModifier;
import consulo.haxe.java.psi.MethodSignatureBackedByPsiMethod;
import org.jspecify.annotations.Nullable;

import java.util.*;
import consulo.haxe.java.psi.PsiSubstitutor;

/**
 * Created by ebishton on 11/5/14.
 */
public class HaxeMethodUtils {

  //
  // These functions were mostly lifted from PsiSuperMethodImplUtil.
  // And then we hacked them.
  //
  // We're checking for null instead of using on the arguments because
  // we're adapting to an existing API that's called from the Java implementation.
  //

  private static boolean canHaveSuperMethod(PsiMethod method, boolean allowStaticMethod) {
    // Private really means protected in Haxe, so this version skips the private test.
    if (null == method || method.isConstructor()) return false;
    if (!allowStaticMethod && method.hasModifierProperty(PsiModifier.STATIC)) return false;
    PsiClass parentClass = method.getContainingClass();
    return parentClass != null;
  }

  public static PsiMethod[] findSuperMethods(PsiMethod method) {
    PsiClass myclass = null == method ? null : method.getContainingClass();
    return findSuperMethods(method, myclass);
  }

  public static PsiMethod[] findSuperMethods(PsiMethod method, PsiClass parentClass) {
    if (!canHaveSuperMethod(method, false)) return PsiMethod.EMPTY_ARRAY;
    return findSuperMethodsInternal(method, parentClass);
  }

  //  XXX: The old version of findSuperMethodsInternal called FindSuperMethodSignatures,
  //       which may be a better place for us to put the revised code.
  private static PsiMethod[] findSuperMethodsInternal(PsiMethod method, PsiClass parentClass) {
    if (null == parentClass || null == method) return PsiMethod.EMPTY_ARRAY;
    List<PsiMethod> sooperMethods = new ArrayList<PsiMethod>();
    LinkedList<PsiClass> soopers = new LinkedList<PsiClass>(Arrays.asList(parentClass.getSupers()));
    while (!soopers.isEmpty()) {
      PsiClass sooper = soopers.pollFirst();
      // Get the super-method on the closest superclass that contains the method.
      PsiMethod sooperMethod = sooper.findMethodBySignature(method, true);
      if (null != sooperMethod) {
        sooperMethods.add(sooperMethod);
        soopers.addAll(Arrays.asList(sooperMethod.getContainingClass().getSupers()));
      }
    }
    return sooperMethods.toArray(PsiMethod.EMPTY_ARRAY);
  }

  public static List<MethodSignatureBackedByPsiMethod> findSuperMethodSignaturesIncludingStatic(PsiMethod method) {
    if (!canHaveSuperMethod(method, true)) return Collections.emptyList();
    return findSuperMethodSignatures(method, null, true);
  }

  private static List<MethodSignatureBackedByPsiMethod> findSuperMethodSignatures(PsiMethod method,
                                                                                  PsiClass parentClass,
                                                                                  boolean allowStaticMethod) {

    // Consulo: no Java SuperMethodsSearch - walk the supers directly
    List<MethodSignatureBackedByPsiMethod> result = new ArrayList<>();
    for (PsiMethod superMethod : findSuperMethodsInternal(method, parentClass != null ? parentClass : method.getContainingClass())) {
      result.add(MethodSignatureBackedByPsiMethod.create(superMethod, PsiSubstitutor.EMPTY));
    }
    return result;
  }


  @Nullable
  public static PsiMethod findDeepestSuperMethod(PsiMethod method) {
    if (!canHaveSuperMethod(method, false)) return null;
    PsiMethod[] deepest = findDeepestSuperMethods(method);
    return deepest.length == 0 ? null : deepest[0];
  }

  public static PsiMethod[] findDeepestSuperMethods(PsiMethod method) {
    if (!canHaveSuperMethod(method, false)) return PsiMethod.EMPTY_ARRAY;
    // Consulo: no Java DeepestSuperMethodsSearch - the last super method found is the deepest one
    PsiMethod[] supers = findSuperMethodsInternal(method, method.getContainingClass());
    return supers.length == 0 ? PsiMethod.EMPTY_ARRAY : new PsiMethod[]{supers[supers.length - 1]};
  }

}
