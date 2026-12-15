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
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeNewExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeReference;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeSuperExpression;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiMember;
import consulo.haxe.java.psi.PsiMethod;
import consulo.haxe.java.psi.PsiModifier;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.project.Project;
import consulo.ui.ex.tree.NodeDescriptor;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;

/**
 * Created by ebishton on 1/9/15.  Lifted from JavaCallReferenceProcessor.
 *
 * Consulo: the Java plugin's CallReferenceProcessor extension point and JavaCallHierarchyData do not exist here, so this
 * is a plain helper called by {@link HaxeCallerMethodsTreeStructure}, and {@link CallData} carries the fields itself.
 */
@CustomLog
public class HaxeCallReferenceProcessor {

  public static class CallData {
    private final PsiClass myOriginalClass;
    private final PsiMethod myMethodToFind;
    private final PsiMethod myMethod;
    private final Set<PsiMethod> myMethodsToFind;
    private final NodeDescriptor myNodeDescriptor;
    private final Map<PsiMember, NodeDescriptor<?>> myResultMap;
    private final Project myProject;
    HaxeHierarchyTimeoutHandler myTimeoutHandler;

    public CallData(PsiClass originalClass,
                    PsiMethod methodToFind,
                    PsiMethod method,
                    Set<PsiMethod> methodsToFind,
                    NodeDescriptor nodeDescriptor,
                    Map<PsiMember, NodeDescriptor<?>> resultMap,
                    Project project,
                    HaxeHierarchyTimeoutHandler timeoutHandler) {
      myOriginalClass = originalClass;
      myMethodToFind = methodToFind;
      myMethod = method;
      myMethodsToFind = methodsToFind;
      myNodeDescriptor = nodeDescriptor;
      myResultMap = resultMap;
      myProject = project;
      myTimeoutHandler = timeoutHandler;
    }

    public PsiClass getOriginalClass() {
      return myOriginalClass;
    }

    public PsiMethod getMethodToFind() {
      return myMethodToFind;
    }

    public PsiMethod getMethod() {
      return myMethod;
    }

    public Set<PsiMethod> getMethodsToFind() {
      return myMethodsToFind;
    }

    public NodeDescriptor getNodeDescriptor() {
      return myNodeDescriptor;
    }

    public Map<PsiMember, NodeDescriptor<?>> getResultMap() {
      return myResultMap;
    }

    public Project getProject() {
      return myProject;
    }

    public HaxeHierarchyTimeoutHandler getTimeoutHandler() {
      return myTimeoutHandler;
    }
  }


  public boolean process(PsiReference reference, CallData data) {
    PsiClass originalClass = data.getOriginalClass();
    PsiMethod method = data.getMethod();
    Set<? extends PsiMethod> methodsToFind = data.getMethodsToFind();
    PsiMethod methodToFind = data.getMethodToFind();
    Map<PsiMember, NodeDescriptor<?>> methodToDescriptorMap = data.getResultMap();
    Project myProject = data.getProject();
    HaxeHierarchyTimeoutHandler timeoutHandler = data.getTimeoutHandler();

    // All done, if we time out.
    if (timeoutHandler.checkAndCancelIfNecessary()) {
      return false;
    }

    if (reference instanceof HaxeReferenceExpression) {
      final PsiElement qualifierElement = ((HaxeReferenceExpression)reference).getQualifier();
      // Consulo: upstream cast the qualifier to HaxeReferenceExpression unchecked; any HaxeReference resolves its class
      final HaxeReference qualifier = qualifierElement instanceof HaxeReference ? (HaxeReference)qualifierElement : null;
      if (qualifier instanceof HaxeSuperExpression) { // filter super.foo() call inside foo() and similar cases (bug 8411)
        // Consulo: PsiUtil.resolveClassInType(qualifier.getPsiType()) -> the Haxe class the qualifier resolves to
        final PsiClass superClass = resolveQualifierClass(qualifier);
        if (superClass == null || originalClass.isInheritor(superClass, true)) {
          return true;
        }
      }
      if (qualifier != null && !methodToFind.hasModifierProperty(PsiModifier.STATIC)) {
        // Consulo: TypeConversionUtil.isAssignable(qualifierType, originalType) -> the qualifier's class is the original
        // class or one of its subclasses
        final PsiClass psiClass = resolveQualifierClass(qualifier);
        if (psiClass != null &&
            !isAssignable(psiClass, originalClass) &&
            methodToFind != method) {
          final PsiMethod callee = psiClass.findMethodBySignature(methodToFind, true);
          if (callee != null && !methodsToFind.contains(callee)) {
            // skip sibling methods
            return true;
          }
        }
      }
    }
    else {
      final PsiElement parent = reference.getElement().getParent();
      // If the parent is a 'new x' expression, but the reference isn't the primary
      // expression, then keep looking.
      if (parent instanceof HaxeNewExpression) {
        if (((HaxeNewExpression)parent).getType().getReferenceExpression() != reference) {
          return true;
        }
      }
      // Consulo: upstream also let references inside Java's PsiAnonymousClass through; the Haxe PSI has none.
      else {
        return true;
      }
    }

    final PsiElement element = reference.getElement();
    final PsiMember key = HaxeCallHierarchyNodeDescriptor.getEnclosingElement(element);
    if (key == null) {
      return true;
    }

    synchronized (methodToDescriptorMap) {
      HaxeCallHierarchyNodeDescriptor d = (HaxeCallHierarchyNodeDescriptor)methodToDescriptorMap.get(key);
      if (d == null) {
        d = new HaxeCallHierarchyNodeDescriptor(myProject, (HaxeCallHierarchyNodeDescriptor)data.getNodeDescriptor(), element, false, true);
        methodToDescriptorMap.put(key, d);
      }
      else if (!d.hasReference(reference)) {
        d.incrementUsageCount();
      }
      d.addReference(reference);
    }
    return false;
  }

  private static @Nullable PsiClass resolveQualifierClass(HaxeReference qualifier) {
    HaxeClass haxeClass = qualifier.resolveHaxeClass().getHaxeClass();
    return haxeClass;
  }

  private static boolean isAssignable(PsiClass qualifierClass, PsiClass originalClass) {
    return qualifierClass == originalClass || qualifierClass.isInheritor(originalClass, true);
  }
}
