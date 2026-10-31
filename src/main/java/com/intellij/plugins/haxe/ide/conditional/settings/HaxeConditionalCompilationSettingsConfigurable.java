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
package com.intellij.plugins.haxe.ide.conditional.settings;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.ApplicationConfigurable;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.ui.Component;
import consulo.ui.IntBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.LabeledLayout;
import consulo.ui.layout.VerticalLayout;

/**
 * Consulo: Consulo UI port of upstream's Swing settings page.
 */
@ExtensionImpl
public class HaxeConditionalCompilationSettingsConfigurable extends SimpleConfigurableByProperties implements ApplicationConfigurable {
  @Override
  public String getId() {
    return "settings.haxe.cc";
  }

  @Override
  public String getParentId() {
    return "settings.haxe";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.settings.cc.name");
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    HaxeConditionalCompilationSettings.State state = HaxeConditionalCompilationSettings.getInstance().getState();
    IntBox dimIntensity = IntBox.create(state.dimIntensityPercent);
    dimIntensity.setRange(0, 100);
    propertyBuilder.add(dimIntensity, () -> state.dimIntensityPercent, value -> state.dimIntensityPercent = value);

    VerticalLayout root = VerticalLayout.create();
    root.add(LabeledLayout.create(HaxeBundle.messageValue("haxe.settings.cc.dim.intensity"), dimIntensity));
    return root;
  }

  @Override
  protected void afterApply() {
    rehighlightOpenProjects();
  }

  /** Dim colors are computed at annotation time - re-analyze to repaint. */
  private static void rehighlightOpenProjects() {
    for (Project project : ProjectManager.getInstance().getOpenProjects()) {
      DaemonCodeAnalyzer.getInstance(project).restart();
    }
  }
}
