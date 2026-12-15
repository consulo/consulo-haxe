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

import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import consulo.annotation.access.RequiredReadAction;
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

/**
 * Created by ebishton on 1/6/15.
 *
 * Consulo: replaces upstream's HaxeCallHierarchyBrowser (a CallHierarchyBrowser subclass) - the platform owns the
 * browser UI and asks this model for the tree structures.
 */
@CustomLog
public class HaxeCallHierarchyModel implements HierarchyModel<HaxeMethod> {
  private final Project myProject;
  private final HaxeMethod myTarget;

  HaxeCallHierarchyModel(Project project, HaxeMethod method) {
    myProject = project;
    myTarget = method;
  }

  @Override
  public HierarchyKind getKind() {
    return StandardHierarchyKinds.CALL;
  }

  @Override
  public HaxeMethod getTarget() {
    return myTarget;
  }

  @Override
  public List<HierarchyViewType> getViewTypes() {
    return List.of(StandardHierarchyViewTypes.CALLER, StandardHierarchyViewTypes.CALLEE);
  }

  // upstream HaxeCallHierarchyProvider#browserActivated switches to the caller view
  @RequiredReadAction
  @Override
  public HierarchyViewType getDefaultViewType() {
    return StandardHierarchyViewTypes.CALLER;
  }

  @Override
  public boolean isScopeSupported() {
    return true;
  }

  @RequiredReadAction
  @Override
  public @Nullable HierarchyTreeStructure createTreeStructure(HierarchyRequest<HaxeMethod> request) {
    final HierarchyViewType typeName = request.getViewType();
    final HaxeMethod psiElement = request.getTarget();
    if (StandardHierarchyViewTypes.CALLER.equals(typeName)) {
      return new HaxeCallerMethodsTreeStructure(myProject, psiElement, request.getScope());
    }
    else if (StandardHierarchyViewTypes.CALLEE.equals(typeName)) {
      return new HaxeCalleeMethodsTreeStructure(myProject, psiElement, request.getScope());
    }
    else {
      log.error("unexpected type: " + typeName);
      return null;
    }
  }

  @RequiredReadAction
  @Override
  public boolean isApplicableElement(PsiElement element) {
    return element instanceof HaxeMethod;
  }

  @RequiredReadAction
  @Override
  public LocalizeValue getBaseOnThisText(PsiElement element) {
    return LanguageEditorLocalize.actionBaseOnThisMethod();
  }
}
