/*
 * Copyright 2018 Ilya Malanin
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
package com.intellij.plugins.haxe.model;

import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.application.util.CachedValuesManager;
import consulo.language.psi.util.LanguageCachedValueUtil;

public class HaxeStdTypesFileModel extends HaxeFileModel {
  public static final String STD_TYPES_HX = "StdTypes.hx";

  private HaxeStdTypesFileModel(HaxeFile file) {
    super(file);
  }

  @Override
  protected boolean isReferencingCurrentFile(FullyQualifiedInfo info) {
    return (info.packageName == null || info.packageName.isEmpty()) && (info.moduleName == null || info.moduleName.isEmpty());
  }

  public static HaxeStdTypesFileModel fromFile(HaxeFile file) {
    return LanguageCachedValueUtil.getProjectPsiDependentCache(file, HaxeStdTypesFileModel::cacheValueProvider);
  }

  private static HaxeStdTypesFileModel cacheValueProvider(HaxeFile file) {
    return new HaxeStdTypesFileModel(file);
  }

}
