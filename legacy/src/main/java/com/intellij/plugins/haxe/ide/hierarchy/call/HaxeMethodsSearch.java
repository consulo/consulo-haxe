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

import consulo.application.ApplicationManager;
import consulo.component.extension.ExtensionPointName;
import consulo.application.util.function.Computable;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyTimeoutHandler;
import com.intellij.psi.PsiAnonymousClass;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiMethod;
import consulo.haxe.java.psi.PsiModifier;
import consulo.content.scope.SearchScope;
import consulo.application.util.query.ExtensibleQueryFactory;
import com.intellij.psi.search.searches.OverridingMethodsSearch;
import consulo.application.util.query.EmptyQuery;
import consulo.application.util.query.Query;
import consulo.application.util.query.QueryExecutor;

/*
 * Created by ebishton on 1/21/15.  Lifted from OverridingMethodsSearch and hacked
 * because (private static) cannotBeOverridden() was incorrect for Haxe.  (Haxe private == Java protected).
 *
 * And then, we needed to add timeout checks to the processing, so we added that here.
 */
public class HaxeMethodsSearch extends ExtensibleQueryFactory<PsiMethod, HaxeMethodsSearch.SearchParameters> {

  // We're going to keep using the OverridingMethodSearch executor.
  public static ExtensionPointName<QueryExecutor<PsiMethod, HaxeMethodsSearch.SearchParameters>> EP_NAME = ExtensionPointName.create("com.intellij.plugins.haxe.haxeMethodsSearch");
  public static final HaxeMethodsSearch INSTANCE = new HaxeMethodsSearch();


  // The Java searcher that we're using (defined in src/META-INF/plugin.xml:<plugins.haxe.haxeMethodsSearch>)
  // expects to get an OverridingMethodsSearch.SearchParameter as an argument.  We can't just use that class
  // directly, because createUniqueResultsQuery() wants a HaxeMethodsSearch.SearchParameters.  So, we just
  // make one in terms of the other.
  public static class SearchParameters extends OverridingMethodsSearch.SearchParameters {
    public SearchParameters(final PsiMethod aClass, SearchScope scope, final boolean checkDeep) {
      super(aClass, scope, checkDeep);
    }
  }

  private HaxeMethodsSearch() {
    super(EP_NAME);
  }

  public static Query<PsiMethod> search(final PsiMethod method, SearchScope scope, final boolean checkDeep, HaxeHierarchyTimeoutHandler timeoutHandler) {
    if (ApplicationManager.getApplication().runReadAction(new Computable<Boolean>() {
      @Override
      public Boolean compute() {
        return cannotBeOverriden(method);
      }
    })) return EmptyQuery.getEmptyQuery(); // Optimization
    return INSTANCE.createUniqueResultsQuery(new SearchParameters(method, scope, checkDeep));
  }

  private static boolean cannotBeOverriden(final PsiMethod method) {
    // In Haxe, private really means what protected means in Java.
    // There is no final keyword, either.
    final PsiClass parentClass = method.getContainingClass();
    return parentClass == null
           || method.isConstructor()
           || method.hasModifierProperty(PsiModifier.STATIC)
           || parentClass instanceof PsiAnonymousClass;
  }

  public static Query<PsiMethod> search(final PsiMethod method, final boolean checkDeep, HaxeHierarchyTimeoutHandler timeoutHandler) {
    return search(method, ApplicationManager.getApplication().runReadAction(new Computable<SearchScope>() {
      @Override
      public SearchScope compute() {
        return method.getUseScope();
      }
    }), checkDeep, timeoutHandler);
  }

  public static Query<PsiMethod> search(final PsiMethod method, HaxeHierarchyTimeoutHandler timeoutHandler) {
    return search(method, true, timeoutHandler);
  }

}
