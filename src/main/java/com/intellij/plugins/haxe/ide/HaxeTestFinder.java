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
package com.intellij.plugins.haxe.ide;

import consulo.util.lang.Pair;
import com.intellij.plugins.haxe.lang.psi.indexes.unified.HaxeClassNameUnifiedIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.HaxeClassNameStubIndex;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.editor.testIntegration.TestFinder;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import consulo.annotation.component.ExtensionImpl;

/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
public class HaxeTestFinder implements TestFinder {
  @Override
  public HaxeClass findSourceElement(PsiElement from) {
    return PsiTreeUtil.getStubOrPsiParentOfType(from, HaxeClass.class);
  }

  @Override
  public Collection<PsiElement> findTestsForClass(PsiElement element) {
    final HaxeClass haxeClass = findSourceElement(element);
    if (haxeClass == null) {
      return Collections.emptyList();
    }
    final Collection<PsiElement> result = new HashSet<PsiElement>();
    String qualifiedName = haxeClass.getQualifiedName();
    if(qualifiedName!= null) {
      final Pair<String, String> packageAndName = HaxeResolveUtil.splitQName(qualifiedName);
      final GlobalSearchScope searchScope = GlobalSearchScope.projectScope(element.getProject());
      result.addAll(HaxeClassNameUnifiedIndex.getByNameFiltered(packageAndName.getSecond() + "Test", element.getProject(), searchScope));
      result.addAll(HaxeClassNameUnifiedIndex.getByNameFiltered("Test" + packageAndName.getSecond(), element.getProject(), searchScope));
    }
    return result;
  }

  @Override
  public Collection<PsiElement> findClassesForTest(PsiElement element) {
    final HaxeClass haxeClass = findSourceElement(element);
    if (haxeClass == null) {
      return Collections.emptyList();
    }
    final Collection<PsiElement> result = new HashSet<PsiElement>();
    String qualifiedName = haxeClass.getQualifiedName();
    if (qualifiedName!= null) {
      final Pair<String, String> packageAndName = HaxeResolveUtil.splitQName(qualifiedName);
      final GlobalSearchScope searchScope = GlobalSearchScope.projectScope(element.getProject());
      final String className = packageAndName.getSecond();
      if (className.startsWith("Test")) {
        final String name = className.substring("Test".length());
        result.addAll(HaxeClassNameUnifiedIndex.getByNameFiltered(name, element.getProject(), searchScope));
      }
      if (className.endsWith("Test")) {
        final String name = className.substring(0, className.length() - "Test".length());
        result.addAll(HaxeClassNameUnifiedIndex.getByNameFiltered(name, element.getProject(), searchScope));
      }
    }
    return result;
  }

  @Override
  public boolean isTest(PsiElement element) {
    final HaxeClass haxeClass = findSourceElement(element);
    if (haxeClass == null) {
      return false;
    }
    final String className = haxeClass.getName();
    return className != null && (className.startsWith("Test") || className.endsWith("Test"));
  }
}
