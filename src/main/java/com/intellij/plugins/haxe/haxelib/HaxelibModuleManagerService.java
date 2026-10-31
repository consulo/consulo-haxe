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

import consulo.application.ApplicationManager;
import consulo.externalSystem.autoimport.ExternalSystemProjectTracker;
import consulo.module.Module;
import consulo.module.event.ModuleListener;
import consulo.project.Project;
import consulo.project.event.ProjectManagerListener;
import com.intellij.plugins.haxe.haxelib.definitions.HaxeDefineDetectionManager;
import lombok.CustomLog;

import java.util.List;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import consulo.annotation.component.TopicImpl;

/**
 * Manage the module lifecycle, primarily for class path info.
 */
@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
@Singleton
@CustomLog
@TopicImpl(ComponentScope.APPLICATION)
public final class HaxelibModuleManagerService implements ProjectManagerListener, ModuleListener {

  static {      // Take this out when finished debugging.
  }

  public HaxelibModuleManagerService() { }


  //For project open see HaxelibProjectStartActivity
  @Override
  public void projectClosed(Project project) {
    if (log.isDebugEnabled()) log.debug("Project closed event for  " + project.getName());

    if (!ApplicationManager.getApplication().isUnitTestMode()) {
      HaxelibProjectUpdater.getInstance().closeProject(project);
    }
  }

  // The legacy updater only tracks projects with HAXE_MODULE-type modules
  // (see HaxelibProjectStartActivity); v2 projects have no tracker and must not
  // trigger external-system refreshes from here.

  public void modulesAdded(Project project, List<? extends Module> modules) {
    if (HaxelibProjectUpdater.getInstance().findProjectTracker(project) == null) return;
    for (Module module : modules) {
      if (log.isDebugEnabled()) log.debug("Module added event for " + module.getName());
      ExternalSystemProjectTracker.getInstance(project).scheduleProjectRefresh();
    }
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
