/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2015 AS3Boyan
 * Copyright 2014-2015 Elias Ku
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
package com.intellij.plugins.haxe.ide.hierarchy.call;

import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyTimeoutHandler;
import com.intellij.plugins.haxe.lang.psi.HaxeAnonymousType;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import consulo.application.ReadAction;
import consulo.application.util.query.EmptyQuery;
import consulo.application.util.query.Query;
import consulo.content.scope.SearchScope;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiMethod;
import consulo.haxe.java.psi.PsiModifier;
import consulo.language.psi.PsiElement;
import consulo.language.psi.search.DefinitionsScopedSearch;

/*
 * Created by ebishton on 1/21/15.  Lifted from OverridingMethodsSearch and hacked
 * because (private static) cannotBeOverridden() was incorrect for Haxe.  (Haxe private == Java protected).
 *
 * And then, we needed to add timeout checks to the processing, so we added that here.
 *
 * Consulo: upstream ran the Java plugin's OverridingMethodsSearch executor through its own query factory and extension
 * point. Without the Java plugin, the overriding methods come from DefinitionsScopedSearch, which Haxe answers with
 * HaxeInheritanceDefinitionsSearcher (sub-class members of the same name).
 */
public class HaxeMethodsSearch {

  private HaxeMethodsSearch() {
  }

  public static Query<PsiMethod> search(final PsiMethod method, SearchScope scope, final boolean checkDeep, HaxeHierarchyTimeoutHandler timeoutHandler) {
    if (ReadAction.compute(() -> cannotBeOverriden(method))) return EmptyQuery.getEmptyQuery(); // Optimization
    final PsiElement target = ReadAction.compute(() -> searchTarget(method));
    return DefinitionsScopedSearch.search(target, scope, checkDeep)
      .filtering(element -> element instanceof PsiMethod && element != method)
      .mapping(PsiMethod.class::cast);
  }

  /** HaxeInheritanceDefinitionsSearcher looks up members by their name element. */
  private static PsiElement searchTarget(final PsiMethod method) {
    if (method instanceof HaxeMethod haxeMethod) {
      HaxeComponentName componentName = haxeMethod.getComponentName();
      if (componentName != null) return componentName;
    }
    return method;
  }

  private static boolean cannotBeOverriden(final PsiMethod method) {
    // In Haxe, private really means what protected means in Java.
    // There is no final keyword, either.
    final PsiClass parentClass = method.getContainingClass();
    return parentClass == null
           || method.isConstructor()
           || method.hasModifierProperty(PsiModifier.STATIC)
           // Consulo: Java's PsiAnonymousClass -> the Haxe anonymous type
           || parentClass instanceof HaxeAnonymousType;
  }

  public static Query<PsiMethod> search(final PsiMethod method, final boolean checkDeep, HaxeHierarchyTimeoutHandler timeoutHandler) {
    return search(method, ReadAction.compute(method::getUseScope), checkDeep, timeoutHandler);
  }

  public static Query<PsiMethod> search(final PsiMethod method, HaxeHierarchyTimeoutHandler timeoutHandler) {
    return search(method, true, timeoutHandler);
  }

}
