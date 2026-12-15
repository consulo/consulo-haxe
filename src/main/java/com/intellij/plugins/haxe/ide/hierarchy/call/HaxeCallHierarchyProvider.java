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
package com.intellij.plugins.haxe.ide.hierarchy.call;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyUtils;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.dataContext.DataContext;
import consulo.language.Language;
import consulo.language.editor.hierarchy.HierarchyKind;
import consulo.language.editor.hierarchy.HierarchyModel;
import consulo.language.editor.hierarchy.HierarchyProvider;
import consulo.language.editor.hierarchy.StandardHierarchyKinds;
import consulo.project.Project;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

/**
 * Created by ebishton on 9/3/14.
 */
@CustomLog
@ExtensionImpl
public class HaxeCallHierarchyProvider implements HierarchyProvider<HaxeMethod> {

  @Override
  public HierarchyKind getKind() {
    return StandardHierarchyKinds.CALL;
  }

  /**
   * Returns the element for which the hierarchy should be displayed.
   *
   * @param context the data context for the action invocation.
   * @return the target element, or null if the action is not applicable in this context.
   */
  @Nullable
  @Override
  @RequiredReadAction
  public HaxeMethod getTarget(DataContext context) {
    if ( log.isDebugEnabled() ) {
      log.debug( "getTarget " + context );
    }

    HaxeMethod foundMethod = HaxeHierarchyUtils.getTargetMethod(context);
    return foundMethod;
  }

  /**
   * Creates the model for viewing the hierarchy of the specified element.
   * Consulo: createHierarchyBrowser -> createModel; browserActivated's view choice -> HaxeCallHierarchyModel#getDefaultViewType
   */
  @Override
  @RequiredReadAction
  public HierarchyModel<HaxeMethod> createModel(Project project, HaxeMethod element) {
    if ( log.isDebugEnabled() ) {
      log.debug( "createModel " + element );
    }
    return new HaxeCallHierarchyModel(project, element);
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }
}
