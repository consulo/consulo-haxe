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
package com.intellij.plugins.haxe.ide.editor;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.*;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.ide.navigationToolbar.StructureAwareNavBarModelExtension;
import consulo.language.Language;
import org.jspecify.annotations.Nullable;

/**
 * Breadcrumbs and the navigation bar inside Haxe files: the structure view's
 * types and functions.
 * <p>
 * Consulo: upstream's BreadcrumbsProvider (HaxeBreadcrumbsInfoProvider) - breadcrumbs
 * come from the structure-aware navigation bar extension here.
 */
@ExtensionImpl
public class HaxeNavBarExtension extends StructureAwareNavBarModelExtension {
  @Override
  protected Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @RequiredReadAction
  @Override
  public @Nullable String getPresentableText(Object object) {
    String name = switch (object) {
      case HaxeClassDeclaration declaration -> declaration.getName();
      case HaxeExternClassDeclaration declaration -> declaration.getName();
      case HaxeInterfaceDeclaration declaration -> declaration.getName();
      case HaxeExternInterfaceDeclaration declaration -> declaration.getName();
      case HaxeEnumDeclaration declaration -> declaration.getName();
      case HaxeAbstractTypeDeclaration declaration -> declaration.getName();
      case HaxeTypedefDeclaration declaration -> declaration.getName();
      case HaxeMethodDeclaration declaration -> declaration.getName();
      case HaxeLocalFunctionDeclaration declaration -> declaration.getName();
      default -> null;
    };
    return name;
  }
}
