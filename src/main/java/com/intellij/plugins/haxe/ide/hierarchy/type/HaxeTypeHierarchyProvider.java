/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.ide.hierarchy.type;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyUtils;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.dataContext.DataContext;
import consulo.language.Language;
import consulo.language.editor.hierarchy.HierarchyKind;
import consulo.language.editor.hierarchy.HierarchyModel;
import consulo.language.editor.hierarchy.HierarchyProvider;
import consulo.language.editor.hierarchy.StandardHierarchyKinds;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

/**
 * Created by ebishton on 9/3/14.
 */
@ExtensionImpl
public class HaxeTypeHierarchyProvider implements HierarchyProvider<HaxeClass> {

  @Override
  public HierarchyKind getKind() {
    return StandardHierarchyKinds.TYPE;
  }

  @Nullable
  @Override
  @RequiredReadAction
  public HaxeClass getTarget(DataContext context) {
    HaxeClass clazz = HaxeHierarchyUtils.getContainingClass(
                                  context, false /* No anonymous classes */ );
    if (null == clazz) {
      HaxeFile f = HaxeHierarchyUtils.getContainingFile(context);
      if (f != null) {
        HaxeClass[] classes = HaxeHierarchyUtils.getClassArray(f);
        return classes.length > 0 ? classes[0] : null;
      }
    }

    return clazz;
  }

  // Consulo: createHierarchyBrowser -> createModel; browserActivated's view choice -> HaxeTypeHierarchyModel#getDefaultViewType
  @Override
  @RequiredReadAction
  public HierarchyModel<HaxeClass> createModel(Project project, HaxeClass target) {
    return new HaxeTypeHierarchyModel(project, target);
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }
}
