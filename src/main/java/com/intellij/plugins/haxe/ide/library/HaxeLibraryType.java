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
package com.intellij.plugins.haxe.ide.library;

import consulo.module.Module;
import com.intellij.openapi.module.ModuleType;
import consulo.project.Project;
import consulo.content.library.DummyLibraryProperties;
import consulo.content.library.LibraryType;
import consulo.content.library.NewLibraryConfiguration;
import consulo.content.library.PersistentLibraryKind;
import consulo.content.library.LibraryTypeService;
import consulo.content.library.ui.LibraryEditorComponent;
import consulo.content.library.ui.LibraryPropertiesEditor;
import consulo.content.library.ui.LibraryRootsComponentDescriptor;
import com.intellij.openapi.roots.ui.configuration.FacetsProvider;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.content.library.LibraryTypeService;
import consulo.ui.image.Image;
import consulo.annotation.component.ExtensionImpl;

/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
public class HaxeLibraryType extends LibraryType<DummyLibraryProperties> {
  public static final PersistentLibraryKind<DummyLibraryProperties> HAXE_LIBRARY =
    new PersistentLibraryKind<DummyLibraryProperties>("Haxe") {
      @Override
      public DummyLibraryProperties createDefaultProperties() {
        return new DummyLibraryProperties();
      }
    };

  public HaxeLibraryType() {
    super(HAXE_LIBRARY);
  }

  @Override
  public String getCreateActionName() {
    return "Haxe";
  }

  @Override
  public boolean isSuitableModule(Module module, FacetsProvider facetsProvider) {
    return HaxeModuleType.isHaxeModule(module);
  }

  @Override
  public NewLibraryConfiguration createNewLibrary(JComponent parentComponent,
                                                  @Nullable VirtualFile contextDirectory,
                                                  Project project) {

    return LibraryTypeService.getInstance()
      .createLibraryFromFiles(createLibraryRootsComponentDescriptor(), parentComponent, contextDirectory, this, project);
  }

  @Override
  public LibraryRootsComponentDescriptor createLibraryRootsComponentDescriptor() {
    return new HaxeLibraryRootsComponentDescriptor();
  }

  @Override
  public LibraryPropertiesEditor createPropertiesEditor(LibraryEditorComponent<DummyLibraryProperties> component) {
    return null;
  }

  @Override
  public @Nullable Image getIcon(@Nullable DummyLibraryProperties properties) {
    return icons.HaxeIcons.HAXE_LOGO;
  }

  public static HaxeLibraryType getInstance() {
    return LibraryType.EP_NAME.findExtension(HaxeLibraryType.class);
  }
}
