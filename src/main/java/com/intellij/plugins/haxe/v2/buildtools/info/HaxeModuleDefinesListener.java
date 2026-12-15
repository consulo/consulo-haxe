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
package com.intellij.plugins.haxe.v2.buildtools.info;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.haxe.module.extension.HaxeModuleExtension;
import consulo.language.util.ModuleUtilCore;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.module.content.layer.event.ModuleRootEvent;
import consulo.module.content.layer.event.ModuleRootListener;
import consulo.project.Project;
import jakarta.inject.Inject;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Re-lexes the conditional Haxe files when the defines of a Haxe module
 * extension change: a committed module extension fires a roots change, and the
 * defines it carries are part of what {@code #if} evaluates against.
 */
@TopicImpl(ComponentScope.PROJECT)
public final class HaxeModuleDefinesListener implements ModuleRootListener {
  private final Project project;
  private volatile Map<String, Map<String, String>> lastDefines;

  @Inject
  public HaxeModuleDefinesListener(Project project) {
    this.project = project;
  }

  @Override
  public void rootsChanged(ModuleRootEvent event) {
    Map<String, Map<String, String>> current = moduleDefines();
    Map<String, Map<String, String>> previous = lastDefines;
    lastDefines = current;
    // the first event only records the state: files lexed before it already used these defines
    if (previous == null || Objects.equals(previous, current)) return;
    AppExecutorUtil.getAppExecutorService().execute(() -> HaxeDefineContextInvalidator.invalidateConditionalFiles(project));
  }

  private Map<String, Map<String, String>> moduleDefines() {
    Map<String, Map<String, String>> result = new HashMap<>();
    for (Module module : ModuleManager.getInstance(project).getModules()) {
      HaxeModuleExtension extension = ModuleUtilCore.getExtension(module, HaxeModuleExtension.class);
      if (extension != null) {
        result.put(module.getName(), extension.getDefinesMap());
      }
    }
    return result;
  }
}
