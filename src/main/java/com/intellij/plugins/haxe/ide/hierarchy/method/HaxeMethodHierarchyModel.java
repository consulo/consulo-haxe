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
package com.intellij.plugins.haxe.ide.hierarchy.method;

import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import consulo.annotation.access.RequiredReadAction;
import consulo.ide.localize.IdeLocalize;
import consulo.language.editor.hierarchy.HierarchyKind;
import consulo.language.editor.hierarchy.HierarchyLegendEntry;
import consulo.language.editor.hierarchy.HierarchyModel;
import consulo.language.editor.hierarchy.HierarchyOption;
import consulo.language.editor.hierarchy.HierarchyRequest;
import consulo.language.editor.hierarchy.HierarchyTreeStructure;
import consulo.language.editor.hierarchy.HierarchyViewType;
import consulo.language.editor.hierarchy.StandardHierarchyKinds;
import consulo.language.editor.hierarchy.StandardHierarchyViewTypes;
import consulo.language.editor.localize.LanguageEditorLocalize;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Created by ebishton on 11/1/14.
 *
 * Consulo: replaces upstream's HaxeMethodHierarchyBrowser (a MethodHierarchyBrowser subclass) - the platform owns the
 * browser UI and asks this model for the tree structure.
 */
@CustomLog
public class HaxeMethodHierarchyModel implements HierarchyModel<HaxeMethod> {

  private static final HierarchyOption HIDE_NOT_IMPLEMENTED = new HierarchyOption(
    "haxe.method.hierarchy.hide.not.implemented",
    LanguageEditorLocalize.actionHideNonImplementations(),
    PlatformIconGroup.gutterImplementedmethod(),
    false
  );

  // Haxe has no abstract methods, so there is no "should define" state (see HaxeMethodHierarchyNodeDescriptor#calculateState)
  private static final List<HierarchyLegendEntry> LEGEND = List.of(
    new HierarchyLegendEntry(PlatformIconGroup.hierarchyMethoddefined(), IdeLocalize.hierarchyLegendMethodIsDefinedInClass()),
    new HierarchyLegendEntry(PlatformIconGroup.hierarchyMethodnotdefined(), IdeLocalize.hierarchyLegendMethodDefinedInSuperclass())
  );

  private final Project myProject;
  private final HaxeMethod myTarget;

  public HaxeMethodHierarchyModel(final Project project, final HaxeMethod method) {
    myProject = project;
    myTarget = method;
  }

  @Override
  public HierarchyKind getKind() {
    return StandardHierarchyKinds.METHOD;
  }

  @Override
  public HaxeMethod getTarget() {
    return myTarget;
  }

  @Override
  public List<HierarchyViewType> getViewTypes() {
    return List.of(StandardHierarchyViewTypes.METHOD);
  }

  @RequiredReadAction
  @Override
  public HierarchyViewType getDefaultViewType() {
    return StandardHierarchyViewTypes.METHOD;
  }

  @Override
  public List<HierarchyOption> getOptions() {
    return List.of(HIDE_NOT_IMPLEMENTED);
  }

  @Override
  public List<HierarchyLegendEntry> getLegend() {
    return LEGEND;
  }

  @RequiredReadAction
  @Override
  public @Nullable HierarchyTreeStructure createTreeStructure(HierarchyRequest<HaxeMethod> request) {
    HierarchyViewType typeName = request.getViewType();
    if (!StandardHierarchyViewTypes.METHOD.equals(typeName)) {
      log.error("unexpected type: " + typeName);
      return null;
    }
    return new HaxeMethodHierarchyTreeStructure(myProject, request.getTarget(), request.isEnabled(HIDE_NOT_IMPLEMENTED));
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
