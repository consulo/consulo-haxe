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
package com.intellij.plugins.haxe.ide.hierarchy.type;

import com.intellij.plugins.haxe.ide.hierarchy.type.treestructures.HaxeSubtypesHierarchyTreeStructure;
import com.intellij.plugins.haxe.ide.hierarchy.type.treestructures.HaxeSupertypesHierarchyTreeStructure;
import com.intellij.plugins.haxe.ide.hierarchy.type.treestructures.HaxeTypeHierarchyTreeStructure;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import consulo.annotation.access.RequiredReadAction;
import consulo.haxe.java.psi.PsiClass;
import consulo.language.editor.hierarchy.HierarchyKind;
import consulo.language.editor.hierarchy.HierarchyModel;
import consulo.language.editor.hierarchy.HierarchyRequest;
import consulo.language.editor.hierarchy.HierarchyTreeStructure;
import consulo.language.editor.hierarchy.HierarchyViewType;
import consulo.language.editor.hierarchy.StandardHierarchyKinds;
import consulo.language.editor.hierarchy.StandardHierarchyViewTypes;
import consulo.language.editor.localize.LanguageEditorLocalize;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.List;

import static com.intellij.plugins.haxe.ide.hierarchy.type.treestructures.HaxeSubtypesHierarchyTreeStructure.getSuperTypesAsArray;

/**
 * Created by srikanthg on 10/23/14.
 *
 * Consulo: replaces upstream's HaxeTypeHierarchyBrowser (a TypeHierarchyBrowser subclass) - the platform owns the
 * browser UI and asks this model for the tree structures.
 */
@CustomLog
public class HaxeTypeHierarchyModel implements HierarchyModel<HaxeClass> {
  private final Project myProject;
  private final HaxeClass myTarget;

  public HaxeTypeHierarchyModel(Project project, HaxeClass target) {
    myProject = project;
    myTarget = target;
  }

  @Override
  public HierarchyKind getKind() {
    return StandardHierarchyKinds.TYPE;
  }

  @Override
  public HaxeClass getTarget() {
    return myTarget;
  }

  @Override
  public List<HierarchyViewType> getViewTypes() {
    return List.of(StandardHierarchyViewTypes.CLASS, StandardHierarchyViewTypes.SUPERTYPES, StandardHierarchyViewTypes.SUBTYPES);
  }

  // upstream HaxeTypeHierarchyProvider#browserActivated: interfaces open on their subtypes
  @RequiredReadAction
  @Override
  public HierarchyViewType getDefaultViewType() {
    return myTarget.isInterface() ? StandardHierarchyViewTypes.SUBTYPES : StandardHierarchyViewTypes.CLASS;
  }

  @Override
  public boolean isScopeSupported() {
    return true;
  }

  @Override
  public boolean isScopeApplicable(HierarchyViewType viewType) {
    return !StandardHierarchyViewTypes.SUPERTYPES.equals(viewType);
  }

  @RequiredReadAction
  @Override
  public @Nullable HierarchyTreeStructure createTreeStructure(HierarchyRequest<HaxeClass> request) {
    final HierarchyViewType typeName = request.getViewType();
    final PsiClass psiElement = request.getTarget();
    HierarchyTreeStructure currentActiveTree = null;
    if (StandardHierarchyViewTypes.SUPERTYPES.equals(typeName)) {
      currentActiveTree = new HaxeSupertypesHierarchyTreeStructure(myProject, psiElement);
    }
    else if (StandardHierarchyViewTypes.SUBTYPES.equals(typeName)) {
      currentActiveTree = new HaxeSubtypesHierarchyTreeStructure(myProject, psiElement, request.getScope());
    }
    else if (StandardHierarchyViewTypes.CLASS.equals(typeName)) {
      // Consulo: upstream precomputed the super types in collectInfo() to keep them off the EDT; the platform
      // builds tree structures under a read action off the EDT, so they are computed here.
      currentActiveTree = new HaxeTypeHierarchyTreeStructure(myProject, psiElement, request.getScope(), getSuperTypesAsArray(psiElement));
    }
    else {
      log.error("unexpected type: " + typeName);
    }
    return currentActiveTree;
  }

  @RequiredReadAction
  @Override
  public boolean isApplicableElement(PsiElement element) {
    return element instanceof HaxeClass;
  }

  @RequiredReadAction
  @Override
  public LocalizeValue getBaseOnThisText(PsiElement element) {
    return LanguageEditorLocalize.actionBaseOnThisClass();
  }
}
