/*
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
package com.intellij.plugins.haxe.util;

import consulo.project.Project;
import consulo.project.ProjectManager;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;

public class HaxeProjectUtil {
  private HaxeProjectUtil() {} // Static interface only.

  /**
   * Gets the most likely "current" project.  When multiple projects are available,
   * checks for the SDK type.
   *
   * This should only be used when no other information (e.g. {@link Project},
   * {@link consulo.module.Module},
   * {@link consulo.language.psi.PsiElement}, or {@link consulo.language.ast.ASTNode})
   * is available to give the project information.
   *
   * XXX: We *could* check the module types to see if any of them use a Haxe SDK.
   *
   * @return the first open project using a Haxe SDK; the first open project if none
   *         do; the default project if none are open.
   */
  public static Project getLikelyCurrentProject() {
    // Consulo: no project SDK - a project with a Haxe module is the Haxe project
    Project[] projects = ProjectManager.getInstance().getOpenProjects();
    for (Project project : projects) {
      if (!HaxeModuleType.getHaxeModules(project).isEmpty()) {
        return project;
      }
    }
    return projects.length > 0 ? projects[0] : ProjectManager.getInstance().getDefaultProject();
  }
}
