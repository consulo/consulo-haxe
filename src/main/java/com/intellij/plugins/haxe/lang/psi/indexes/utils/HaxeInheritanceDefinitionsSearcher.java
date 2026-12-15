/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017-2019 Eric Bishton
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
package com.intellij.plugins.haxe.lang.psi.indexes.utils;

import consulo.language.psi.search.DefinitionsScopedSearchExecutor;
import consulo.project.util.query.QueryExecutorBase;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.indexes.unified.specialized.HaxeClassInheritanceUnifiedIndex;
import com.intellij.plugins.haxe.lang.psi.indexes.unified.specialized.HaxeTypedefInheritanceUnifiedIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeReferenceExpressionStub;
import com.intellij.plugins.haxe.util.HaxeNamedSubComponentUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.DefinitionsScopedSearch;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.*;

import static com.intellij.plugins.haxe.util.HaxeResolveUtil.getSimpleName;
import java.util.function.Predicate;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeInheritanceDefinitionsSearcher extends QueryExecutorBase<PsiElement, DefinitionsScopedSearch.SearchParameters>
  implements DefinitionsScopedSearchExecutor {

  public HaxeInheritanceDefinitionsSearcher() {
    super(true);
  }




  /** Package access.  This should only be called from HaxeInheritanceDefinitionsSearchExecutor. */
  @Override
  public void processQuery(DefinitionsScopedSearch.SearchParameters queryParameters, Predicate<? super PsiElement> consumer) {
    final PsiElement queryParameterElement = queryParameters.getElement();
    final PsiElement queryParametersParentElement = queryParameterElement.getParent();

    HaxeNamedComponent haxeNamedComponent;
    if (queryParameterElement instanceof HaxeClass haxeClass) {
      haxeNamedComponent = haxeClass;
    }
    else if (queryParametersParentElement instanceof HaxeNamedComponent && queryParameterElement instanceof HaxeComponentName) {
      haxeNamedComponent = (HaxeNamedComponent)queryParametersParentElement;
    }
    else {
      return;
    }
    if (haxeNamedComponent instanceof HaxeClass) {
      processInheritors(((HaxeClass)haxeNamedComponent).getQualifiedName(), queryParameterElement, consumer);
    }
    else {
      HaxeComponentType componentType = haxeNamedComponent.getComponentType();
      if (componentType == HaxeComponentType.METHOD || componentType == HaxeComponentType.FIELD) {
        final String nameToFind = haxeNamedComponent.getName();
        if (nameToFind == null) return;

        HaxeClass haxeClass = PsiTreeUtil.getStubOrPsiParentOfType(haxeNamedComponent, HaxeClass.class);
        assert haxeClass != null;

        processInheritors(haxeClass.getQualifiedName(), queryParameterElement, element -> {
          for (HaxeNamedComponent subHaxeNamedComponent : HaxeNamedSubComponentUtil.getNamedSubComponentsFromClassType((HaxeClass)element)) {
            if (nameToFind.equals(subHaxeNamedComponent.getName())) {
              consumer.test(subHaxeNamedComponent);
            }
          }
          return true;
        });
      }
    }
  }

  static private void processInheritors(final String qName, final PsiElement context, final Predicate<? super PsiElement> consumer) {
    final Set<String> namesSet = new HashSet<>();
    final LinkedList<String> namesQueue = new LinkedList<>();
    namesQueue.add(qName);
    final Project project = context.getProject();
    final GlobalSearchScope scope = GlobalSearchScope.allScope(project);

    while (!namesQueue.isEmpty()) {
      final String name = namesQueue.pollFirst();
      if (!namesSet.add(name)) continue;

      // Inheritance index keys are SIMPLE names even when source writes a
      // qualified extends reference, so one lookup is complete; false
      // positives (same simple name, different package) are filtered below.
      final String simpleName = getSimpleName(name);
      final Set<HaxeClass> candidates = new LinkedHashSet<>();

      candidates.addAll(HaxeClassInheritanceUnifiedIndex.getBySuper(simpleName, project, scope));
      candidates.addAll(HaxeTypedefInheritanceUnifiedIndex.getBySuper(simpleName, project, scope));

      for (HaxeClass subClass : candidates) {
        if (subClass == null) continue;
        // Post-filter: confirm this class actually directly extends/implements the type we queried.
        // Necessary because the stub index uses simple names as keys, which can produce false positives
        // when multiple types in different packages share the same simple name.
        if (!directlyInheritsFrom(subClass, name, simpleName)) continue;
        if (!consumer.test(subClass)) return;
        final String subQName = subClass.getQualifiedName();
        if (subQName != null) namesQueue.add(subQName);
      }
    }
  }


  private static boolean directlyInheritsFrom(HaxeClass subClass, String targetQName, String targetSimpleName) {

    for (HaxeType type : subClass.getHaxeExtendsList()) {
      HaxeReferenceExpression referenceExpression = type.getReferenceExpression();
      HaxeReferenceExpressionStub stub = referenceExpression.getStub();
      if (stub != null) {
        String refText = stub.getText();
        if(targetQName.equals(refText)) return true;
        if(targetSimpleName.equals(refText)) {
          PsiElement resolve = referenceExpression.resolve();
          String resolvedQname = resolve instanceof HaxeClass haxeClass ? haxeClass.getQualifiedName() : null;
          if (targetQName.equals(resolvedQname)) return true;
        }
      }else {
        if (referenceExpression.textMatches(targetQName)) return true;
        if (referenceExpression.textMatches(targetSimpleName)) {
          PsiElement resolve = referenceExpression.resolve();
          String resolvedQname = resolve instanceof HaxeClass haxeClass ? haxeClass.getQualifiedName() : null;
          if (targetQName.equals(resolvedQname)) return true;
        }
      }
    }
    for (HaxeType type : subClass.getHaxeImplementsList()) {
      HaxeReferenceExpression referenceExpression = type.getReferenceExpression();
      HaxeReferenceExpressionStub stub = referenceExpression.getStub();
      if (stub != null) {
        String refText = stub.getText();
        if (targetQName.equals(refText)) return true;
        if (targetSimpleName.equals(refText)) {
          PsiElement resolve = referenceExpression.resolve();
          String resolvedQname = resolve instanceof HaxeClass haxeClass ? haxeClass.getQualifiedName() : null;
          if (targetQName.equals(resolvedQname)) return true;
        }
      } else {
        if (referenceExpression.textMatches(targetQName)) return true;
        if (referenceExpression.textMatches(targetSimpleName)) {
          PsiElement resolve = referenceExpression.resolve();
          String resolvedQname = resolve instanceof HaxeClass haxeClass ? haxeClass.getQualifiedName() : null;
          if (targetQName.equals(resolvedQname)) return true;
        }
      }
    }
    return false;
  }
}
