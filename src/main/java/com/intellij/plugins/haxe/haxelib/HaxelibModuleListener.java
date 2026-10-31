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
package com.intellij.plugins.haxe.haxelib;

import com.intellij.plugins.haxe.haxelib.definitions.HaxeDefineDetectionManager;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.externalSystem.autoimport.ExternalSystemProjectTracker;
import consulo.module.Module;
import consulo.module.event.ModuleListener;
import consulo.project.Project;
import lombok.CustomLog;

/**
 * Module lifecycle events for the class path info.
 * <p>
 * Consulo: split from {@link HaxelibModuleManagerService} - module events are a project-level topic.
 */
@CustomLog
@TopicImpl(ComponentScope.PROJECT)
public final class HaxelibModuleListener implements ModuleListener {
  // The legacy updater only tracks projects with HAXE_MODULE-type modules
  // (see HaxelibProjectStartActivity); v2 projects have no tracker and must not
  // trigger external-system refreshes from here.

  @Override
  public void moduleAdded(Project project, Module module) {
    if (HaxelibProjectUpdater.getInstance().findProjectTracker(project) == null) return;
    if (log.isDebugEnabled()) log.debug("Module added event for " + module.getName());
    ExternalSystemProjectTracker.getInstance(project).scheduleProjectRefresh();
  }


  @Override
  public void moduleRemoved(Project project, Module module) {
    HaxelibCacheManager.removeInstance(module);
    HaxeDefineDetectionManager.getInstance(project).removeDetectedDefinitions(module);
    HaxelibProjectUpdater.ProjectTracker tracker = HaxelibProjectUpdater.getInstance().findProjectTracker(project);
    if (tracker == null) return;
    tracker.moduleRemoved(module);
    ExternalSystemProjectTracker.getInstance(project).scheduleProjectRefresh();
  }
}
