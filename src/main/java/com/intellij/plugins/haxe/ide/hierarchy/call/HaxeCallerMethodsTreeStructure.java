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
package com.intellij.plugins.haxe.ide.hierarchy.call;

import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyTimeoutHandler;
import consulo.component.ProcessCanceledException;
import consulo.content.scope.SearchScope;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiMember;
import consulo.haxe.java.psi.PsiMethod;
import consulo.language.editor.hierarchy.HierarchyNodeDescriptor;
import consulo.language.editor.hierarchy.HierarchyScope;
import consulo.language.editor.hierarchy.HierarchyTreeStructure;
import consulo.language.psi.search.ReferencesSearch;
import consulo.project.Project;
import consulo.ui.ex.tree.NodeDescriptor;
import consulo.util.collection.ArrayUtil;
import consulo.util.collection.ContainerUtil;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Created by ebishton on 11/5/14.
 */
@CustomLog
public class HaxeCallerMethodsTreeStructure extends HierarchyTreeStructure {

  private final @Nullable HierarchyScope myScopeType;

  /**
   * Should be called in read action
   */
  public HaxeCallerMethodsTreeStructure(Project project, PsiMethod method, final @Nullable HierarchyScope scopeType) {
    super(project, new HaxeCallHierarchyNodeDescriptor(project, null, method, true, false));
    myScopeType = scopeType;
  }

  // Consulo: upstream's disabled ("if (false)") attempt to build the children in a Task.Backgroundable is dropped;
  // the platform already builds hierarchy children in the background.
  @Override
  protected final Object[] buildChildren(final HierarchyNodeDescriptor descriptor) {
    return buildChildrenInternal(descriptor);
  }


  protected final Object[] buildChildrenInternal(final HierarchyNodeDescriptor descriptor) {
    final HaxeHierarchyTimeoutHandler timeoutHandler = new HaxeHierarchyTimeoutHandler();
    // final HaxeDebugTimeLog timeLog = HaxeDebugTimeLog.startNew("buildChildren", HaxeDebugTimeLog.Since.StartAndPrevious);

    try {
      final PsiMember enclosingElement = ((HaxeCallHierarchyNodeDescriptor)descriptor).getEnclosingElement();
      HierarchyNodeDescriptor nodeDescriptor = getBaseDescriptor();
      if (!(enclosingElement instanceof PsiMethod) || nodeDescriptor == null) {
        return ArrayUtil.EMPTY_OBJECT_ARRAY;
      }
      final PsiMethod method = (PsiMethod)enclosingElement;
      final PsiMethod baseMethod = (PsiMethod)((HaxeCallHierarchyNodeDescriptor)nodeDescriptor).getTargetElement();
      // Consulo: no scope means the method's own use scope
      final SearchScope searchScope = myScopeType == null
                                      ? baseMethod.getUseScope()
                                      : getSearchScope(myScopeType, baseMethod.getContainingClass());

      final PsiClass originalClass = method.getContainingClass();
      assert originalClass != null;
      // Consulo: upstream also built a PsiClassType of the original class for Java's TypeConversionUtil;
      // HaxeCallReferenceProcessor compares classes directly.
      final Set<PsiMethod> methodsToFind = new HashSet<PsiMethod>();
      methodsToFind.add(method);

      // timeLog.stampAndEcho("calling method.findDeepestSuperMethods()");
      ContainerUtil.addAll(methodsToFind, method.findDeepestSuperMethods());
      // timeLog.stampAndEcho("beginning to walk " + methodsToFind.size() + " methods");

      final HaxeCallReferenceProcessor processor = new HaxeCallReferenceProcessor();
      final Map<PsiMember, NodeDescriptor<?>> methodToDescriptorMap = new HashMap<PsiMember, NodeDescriptor<?>>();
      for (final PsiMethod methodToFind : methodsToFind) {
        final HaxeCallReferenceProcessor.CallData data =
          new HaxeCallReferenceProcessor.CallData(originalClass, methodToFind, method, methodsToFind,
                                                  descriptor, methodToDescriptorMap, myProject, timeoutHandler);

        // timeLog.stampAndEcho("Looking for references in method: " + methodToFind.getName());
        // Consulo: Java's MethodReferencesSearch -> ReferencesSearch; the CallReferenceProcessor extension point
        // (which only had the Haxe processor for Haxe methods) -> HaxeCallReferenceProcessor directly
        ReferencesSearch.search(methodToFind, searchScope, true).forEach(reference -> {
          processor.process(reference, data);
          // timeLog.stampAndEcho("processing entry in forEach()");
          timeoutHandler.checkAndCancelIfNecessary();
          return !timeoutHandler.isCanceled();
        });

        // timeLog.stampAndEcho("finished with " + methodToFind.getName());
        if (timeoutHandler.checkAndCancelIfNecessary()) break;
      }

      return methodToDescriptorMap.values().toArray(new Object[0]);

    } catch (ProcessCanceledException e) {

      // timeLog.stampAndEcho("ProcessCanceledException was thrown.");
      throw e;

    } finally {

      timeoutHandler.stop(); // Clean up.
      if (timeoutHandler.isCanceled()) {
        // timeLog.stampAndEcho("posting dialog with canceled message");
        timeoutHandler.postCanceledDialog(myProject);
      }
    }

  }

  @Override
  public boolean isAlwaysShowPlus() {
    return true;
  }
}
