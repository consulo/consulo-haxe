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
import consulo.project.Project;
import consulo.project.event.ProjectManagerListener;
import lombok.CustomLog;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;

/**
 * Manage the module lifecycle, primarily for class path info.
 * <p>
 * Consulo: module events are project-level - see {@link HaxelibModuleListener}.
 */
@CustomLog
@TopicImpl(ComponentScope.APPLICATION)
public final class HaxelibModuleManagerService implements ProjectManagerListener {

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
}
