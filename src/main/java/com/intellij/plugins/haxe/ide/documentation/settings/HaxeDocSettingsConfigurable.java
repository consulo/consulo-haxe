/*
 * Copyright 2013-2026 consulo.io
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
package com.intellij.plugins.haxe.ide.documentation.settings;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.ApplicationManager;
import consulo.configurable.ApplicationConfigurable;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.language.psi.PsiManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;

/**
 * Consulo: Consulo UI port of upstream's Swing settings page.
 */
@ExtensionImpl
public class HaxeDocSettingsConfigurable extends SimpleConfigurableByProperties implements ApplicationConfigurable {
  private boolean myVisualsChanged;

  @Override
  public String getId() {
    return "settings.haxe.docs";
  }

  @Override
  public String getParentId() {
    return "settings.haxe";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.settings.docs.name");
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    HaxeDocSettings.State state = HaxeDocSettings.getInstance().getState();
    VerticalLayout root = VerticalLayout.create();

    CheckBox injectCodeFences = CheckBox.create(HaxeBundle.messageValue("haxe.settings.docs.inject.code.fences"));
    propertyBuilder.add(injectCodeFences, () -> state.injectCodeFences, value -> {
      myVisualsChanged |= state.injectCodeFences != value;
      state.injectCodeFences = value;
    });
    root.add(injectCodeFences);

    CheckBox highlightDocMarkup = CheckBox.create(HaxeBundle.messageValue("haxe.settings.docs.highlight.markup"));
    propertyBuilder.add(highlightDocMarkup, () -> state.highlightDocMarkup, value -> {
      myVisualsChanged |= state.highlightDocMarkup != value;
      state.highlightDocMarkup = value;
    });
    root.add(highlightDocMarkup);

    CheckBox completeDocTags = CheckBox.create(HaxeBundle.messageValue("haxe.settings.docs.complete.tags"));
    propertyBuilder.add(completeDocTags, () -> state.completeDocTags, value -> state.completeDocTags = value);
    root.add(completeDocTags);

    CheckBox enterKeepsIndentation = CheckBox.create(HaxeBundle.messageValue("haxe.settings.docs.enter.keeps.indentation"));
    propertyBuilder.add(enterKeepsIndentation, () -> state.enterKeepsIndentation, value -> state.enterKeepsIndentation = value);
    root.add(enterKeepsIndentation);
    return root;
  }

  @Override
  protected void afterApply() {
    if (myVisualsChanged) {
      myVisualsChanged = false;
      rehighlightOpenProjects();
    }
  }

  /** Cached injections and highlighting survive a settings change - drop and re-analyze. */
  private static void rehighlightOpenProjects() {
    for (Project project : ProjectManager.getInstance().getOpenProjects()) {
      ApplicationManager.getApplication().runWriteAction(() -> PsiManager.getInstance(project).dropPsiCaches());
      DaemonCodeAnalyzer.getInstance(project).restart();
    }
  }
}
