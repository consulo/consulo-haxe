/*
 * Copyright 2018 Ilya Malanin
 * Copyright 2018 Eric Bishton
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
package com.intellij.plugins.haxe.ide.folding;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.ApplicationConfigurable;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Consulo: upstream's CodeFoldingOptionsProvider is a folding settings page (like consulo-java's JavaCodeFoldingConfigurable).
 *
 * @see HaxeFoldingSettings
 */
@ExtensionImpl
public class HaxeFoldingOptionsProvider extends SimpleConfigurableByProperties implements ApplicationConfigurable {
  @Override
  public String getId() {
    return "editor.preferences.folding.haxe";
  }

  @Override
  public String getParentId() {
    return "editor.preferences.folding";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.title");
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    VerticalLayout layout = VerticalLayout.create();
    final HaxeFoldingSettings settings = HaxeFoldingSettings.getInstance();

    checkBox(layout, propertyBuilder, "haxe.idea.style.regions", settings::isCollapseHaxePluginStyleRegions, settings::setCollapseHaxePluginStyleRegions);
    checkBox(layout, propertyBuilder, "haxe.flashdevelop.style.regions", settings::isCollapseFlashDevelopStyleRegions, settings::setCollapseFlashDevelopStyleRegions);
    checkBox(layout, propertyBuilder, "haxe.c.as3.style.regions", settings::isCollapseCSharpStyleRegions, settings::setCollapseCSharpStyleRegions);
    checkBox(layout, propertyBuilder, "haxe.unused.conditionally.compiled.code", settings::isCollapseUnusedConditionallyCompiledCode, settings::setCollapseUnusedConditionallyCompiledCode);
    return layout;
  }

  @RequiredUIAccess
  private static void checkBox(VerticalLayout layout, PropertyBuilder propertyBuilder, String key, Supplier<Boolean> getter, Consumer<Boolean> setter) {
    CheckBox checkBox = CheckBox.create(HaxeBundle.messageValue(key));
    propertyBuilder.add(checkBox, getter, setter);
    layout.add(checkBox);
  }
}
