/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2020 Eric Bishton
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

import consulo.language.editor.action.GotoSuperActionHander;
import consulo.language.editor.DaemonBundle;
import consulo.language.editor.action.LanguageCodeInsightActionHandler;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.util.lang.function.Condition;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import com.intellij.plugins.haxe.util.HaxeNamedSubComponentUtil;
import consulo.language.psi.NavigatablePsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.ContainerUtil;

import java.util.ArrayList;
import java.util.List;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.language.editor.ui.navigation.PsiTargetNavigationService;
import consulo.localize.LocalizeValue;

/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
public class HaxeGotoSuperHandler implements GotoSuperActionHander {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public boolean isValidFor(Editor editor, PsiFile file) {
    return file.getLanguage() == HaxeLanguage.INSTANCE;
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) {
    final PsiElement at = file.findElementAt(editor.getCaretModel().getOffset());
    final HaxeComponentName componentName = PsiTreeUtil.getParentOfType(at, HaxeComponentName.class);

    final HaxeClass haxeClass = PsiTreeUtil.getStubOrPsiParentOfType(at, HaxeClass.class);
    final HaxeNamedComponent namedComponent = componentName == null ? haxeClass : (HaxeNamedComponent)componentName.getParent();
    if (at == null || haxeClass == null || namedComponent == null) return;

    final List<HaxeClass> supers = new ArrayList<>() ;
    supers.addAll(HaxeResolveUtil.tryResolveClassesByQName(haxeClass.getHaxeExtendsList()));
    supers.addAll(HaxeResolveUtil.tryResolveClassesByQName(haxeClass.getHaxeImplementsList()));

    final List<HaxeNamedComponent> superItems = HaxeNamedSubComponentUtil.getAllNamedSubComponentsFromClassTypes(supers);

    final HaxeComponentType type = namedComponent.getComponentType();
    if (type == HaxeComponentType.METHOD) {
      final HaxeMethod methodDeclaration = (HaxeMethod)namedComponent;
      tryNavigateToSuperMethod(editor, methodDeclaration, superItems);
    }
    else if (!supers.isEmpty() && namedComponent instanceof HaxeClass) {
      NavigatablePsiElement[] psiElements =  supers.stream()
              .map(HaxeNamedComponent::getComponentName)
              .toArray(NavigatablePsiElement[]::new);

      String title = DaemonBundle.message("navigation.title.subclass", namedComponent.getName(), supers.size(), ":");
      String tab = "Subclasses of " + namedComponent.getName();

      Application.get().getInstance(PsiTargetNavigationService.class)
        .<NavigatablePsiElement>newNavigator(() -> List.of(psiElements))
        .title(LocalizeValue.of(title))
        .findUsagesTitle(LocalizeValue.of(tab))
        .navigate(editor, editor.getProject());
    }
  }

  private static void tryNavigateToSuperMethod(Editor editor,
                                               HaxeMethod methodDeclaration,
                                               List<HaxeNamedComponent> superItems) {
    final String methodName = methodDeclaration.getName();
    if (methodName == null) {
      return;
    }
    final List<HaxeNamedComponent> filteredSuperItems = ContainerUtil.filter(superItems, new Condition<HaxeNamedComponent>() {
      @Override
      public boolean value(HaxeNamedComponent component) {
        return methodName.equals(component.getName());
      }
    });
    if (!filteredSuperItems.isEmpty()) {
      NavigatablePsiElement[] psiElements = HaxeResolveUtil.getComponentNames(filteredSuperItems)
        .toArray(new NavigatablePsiElement[filteredSuperItems.size()]);
      String title = DaemonBundle.message("navigation.title.super.method", methodName);
      Application.get().getInstance(PsiTargetNavigationService.class)
        .<NavigatablePsiElement>newNavigator(() -> List.of(psiElements))
        .title(LocalizeValue.of(title))
        .navigate(editor, editor.getProject());

    }
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }
}
