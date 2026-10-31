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
package com.intellij.plugins.haxe.ide.hierarchy.type.treestructures;

import consulo.ide.impl.idea.ide.hierarchy.HierarchyNodeDescriptor;
import consulo.ide.impl.idea.ide.hierarchy.HierarchyTreeStructure;
import consulo.ui.ex.tree.NodeDescriptor;
import consulo.project.Project;
import com.intellij.plugins.haxe.ide.hierarchy.type.HaxeTypeHierarchyNodeDescriptor;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import consulo.haxe.java.psi.PsiClass;
import consulo.language.psi.PsiElement;
import consulo.content.scope.SearchScope;
import consulo.util.collection.ArrayUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import consulo.language.editor.hierarchy.HierarchyNodeDescriptor;
import consulo.language.editor.hierarchy.HierarchyTreeStructure;

/**
 * Created by srikanthg on 1/5/15.
 */
public final class HaxeSupertypesHierarchyTreeStructure extends HierarchyTreeStructure {

  public HaxeSupertypesHierarchyTreeStructure(final Project project, final PsiClass aClass) {
    super(project, new HaxeTypeHierarchyNodeDescriptor(project, null, aClass, true));
    setBaseElement(myBaseDescriptor); // to set myRoot
  }

  @Override
  protected SearchScope getSearchScope(String scopeType, PsiElement thisClass) {
    return super.getSearchScope(scopeType, thisClass);
  }

  protected final Object[] buildChildren(final HierarchyNodeDescriptor descriptor) {
    final PsiClass theHaxeClass = ((HaxeTypeHierarchyNodeDescriptor) descriptor).getHaxeClass();
    if (null == theHaxeClass) return ArrayUtil.EMPTY_OBJECT_ARRAY;

    List<PsiClass> supers = new ArrayList<>(Arrays.asList(theHaxeClass.getSupers()));
    removeElementsAlreadyInBranch(supers);

    final List<HaxeTypeHierarchyNodeDescriptor> descriptors = new ArrayList<HaxeTypeHierarchyNodeDescriptor>();
    return supers.stream()
            .map(aSuper -> new HaxeTypeHierarchyNodeDescriptor(myProject, descriptor, aSuper, false))
            .toArray();
  }

  // a form of recursion guard for when we get inheritance that loops back on it self
  //class A extends C {}
  //class B extends A {}
  //class C extends B {}
  private void removeElementsAlreadyInBranch(List<PsiClass> subTypeList) {
    NodeDescriptor descriptor = this.getBaseDescriptor();
    while(descriptor  instanceof  HaxeTypeHierarchyNodeDescriptor nodeDescriptor) {
      HaxeClass haxeClass = nodeDescriptor.getHaxeClass();
      if(haxeClass != null)subTypeList.remove(haxeClass);
      descriptor = descriptor.getParentDescriptor();
    }
  }
}