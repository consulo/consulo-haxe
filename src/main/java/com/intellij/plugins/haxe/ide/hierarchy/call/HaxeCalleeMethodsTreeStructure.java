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
import com.intellij.plugins.haxe.lang.psi.HaxeCallExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.HaxeNewExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeReference;
import consulo.application.util.query.Query;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiCodeBlock;
import consulo.haxe.java.psi.PsiMember;
import consulo.haxe.java.psi.PsiMethod;
import consulo.language.editor.hierarchy.HierarchyNodeDescriptor;
import consulo.language.editor.hierarchy.HierarchyScope;
import consulo.language.editor.hierarchy.HierarchyTreeStructure;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Created by ebishton on 1/12/15.
 */
public class HaxeCalleeMethodsTreeStructure extends HierarchyTreeStructure {
  private final @Nullable HierarchyScope myScopeType;

  /**
   * Should be called in read action
   */
  public HaxeCalleeMethodsTreeStructure(final Project project, final PsiMethod method, final @Nullable HierarchyScope scopeType) {
    super(project, new HaxeCallHierarchyNodeDescriptor(project, null, method, true, false));
    myScopeType = scopeType;
  }

  // Consulo: no scope means everything is in scope
  private boolean isInScope(PsiClass baseClass, PsiElement element) {
    return myScopeType == null || isInScope(baseClass, element, myScopeType);
  }

  @Override
  protected final Object[] buildChildren(final HierarchyNodeDescriptor descriptor) {
    final HaxeHierarchyTimeoutHandler timeoutHandler = new HaxeHierarchyTimeoutHandler();

    try {
      final PsiMember enclosingElement = ((HaxeCallHierarchyNodeDescriptor)descriptor).getEnclosingElement();
      if (!(enclosingElement instanceof PsiMethod)) {
        return ArrayUtil.EMPTY_OBJECT_ARRAY;
      }
      final PsiMethod method = (PsiMethod)enclosingElement;

      final ArrayList<PsiMethod> methods = new ArrayList<PsiMethod>();

      final PsiCodeBlock body = method.getBody();
      if (body != null) {
        visitor(body, methods);
      }

      final PsiMethod baseMethod = (PsiMethod)((HaxeCallHierarchyNodeDescriptor)getBaseDescriptor()).getTargetElement();
      final PsiClass baseClass = baseMethod.getContainingClass();

      final HashMap<PsiMethod, HaxeCallHierarchyNodeDescriptor> methodToDescriptorMap = new HashMap<PsiMethod, HaxeCallHierarchyNodeDescriptor>();

      final ArrayList<HaxeCallHierarchyNodeDescriptor> result = new ArrayList<HaxeCallHierarchyNodeDescriptor>();

      for (final PsiMethod calledMethod : methods) {
        if (timeoutHandler.checkAndCancelIfNecessary()) {
          break;
        }

        if (!isInScope(baseClass, calledMethod)) continue;

        HaxeCallHierarchyNodeDescriptor d = methodToDescriptorMap.get(calledMethod);
        if (d == null) {
          d = new HaxeCallHierarchyNodeDescriptor(myProject, descriptor, calledMethod, false, false);
          methodToDescriptorMap.put(calledMethod, d);
          result.add(d);
        }
        else {
          d.incrementUsageCount();
        }
      }

      // also add overriding methods as children
      if (!timeoutHandler.isCanceled()) {
        Query<PsiMethod> query = HaxeMethodsSearch.search(method, timeoutHandler);
        query.forEach(overridingMethod -> {
          if (isInScope(baseClass, overridingMethod)) {
            final HaxeCallHierarchyNodeDescriptor node =
              new HaxeCallHierarchyNodeDescriptor(myProject, descriptor, overridingMethod, false, false);
            if (!result.contains(node)) result.add(node);
          }
          // Consulo: upstream returned checkAndCancelIfNecessary(), which stopped the search after the first
          // result; keep searching until the timeout fires instead.
          return !timeoutHandler.checkAndCancelIfNecessary();
        });
      }

      return ArrayUtil.toObjectArray(result);

    } finally {
      // This is in a finally clause because a cancellation would otherwise throw
      // right past us.

      timeoutHandler.stop(); // Clean up.
      if (timeoutHandler.isCanceled()) {
        timeoutHandler.postCanceledDialog(myProject);
      }
    }
  }

  private static void visitor(final PsiElement element, final ArrayList<PsiMethod> methods) {
    final PsiElement[] children = element.getChildren();
    for (final PsiElement child : children) {
      visitor(child, methods);
      if (child instanceof HaxeCallExpression) {
        //final PsiReference ref = ((HaxeCallExpression)child).getReference();
        // TODO: Fix. This code shouldn't reach down into the expression this way.
        // Expressions should NOT be derived from references, though they are.  This is implemented via the BNF.
        final PsiReference ref = PsiTreeUtil.findChildOfType(child, HaxeReference.class);
        // Consulo: null check, a call on a non-reference expression has no reference child
        final PsiElement resolved = ref == null ? null : ref.resolve();
        if (null != resolved && resolved instanceof HaxeMethod) {
          methods.add((HaxeMethod)resolved);
        }
      }
      else if (child instanceof HaxeNewExpression) {
        final PsiReference ref = child.getReference();
        final PsiElement resolved = ref == null ? null : ref.resolve();
        if (null != resolved && resolved instanceof HaxeMethod) {
          methods.add((HaxeMethod)resolved);
        }
      }
    }
  }
}
