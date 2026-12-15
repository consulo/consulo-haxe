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

import consulo.ide.impl.idea.ide.hierarchy.HierarchyTreeStructure;
import com.intellij.ide.hierarchy.call.CallHierarchyBrowser;
import consulo.project.Project;

import consulo.language.psi.PsiElement;
import consulo.haxe.java.psi.PsiMethod;
import lombok.CustomLog;

/**
 * Created by ebishton on 1/6/15.
 */
@CustomLog
public class HaxeCallHierarchyBrowser extends CallHierarchyBrowser {


  HaxeCallHierarchyBrowser(Project project, PsiMethod method) { super(project, method); }

  @Override
  protected HierarchyTreeStructure createHierarchyTreeStructure(final String typeName, final PsiElement psiElement) {
    if (getCallerType().equals(typeName)) {
      return new HaxeCallerMethodsTreeStructure(myProject, (PsiMethod)psiElement, getCurrentScopeType());
    }
    else if (getCalleeType().equals(typeName)) {
      return new HaxeCalleeMethodsTreeStructure(myProject, (PsiMethod)psiElement, getCurrentScopeType());
    }
    else {
      log.error("unexpected type: " + typeName);
      return null;
    }
  }
}
