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
import consulo.project.ProjectBundle;
import com.intellij.openapi.projectRoots.ui.Util;
import consulo.content.OrderRootType;
import consulo.content.library.ui.AttachRootButtonDescriptor;
import consulo.content.library.ui.LibraryRootsComponentDescriptor;
import consulo.content.library.ui.OrderRootTypePresentation;
import consulo.content.library.ui.RootDetector;
import consulo.content.library.ui.DefaultLibraryRootsComponentDescriptor;
import consulo.content.library.ui.LibraryEditor;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.util.Arrays;
import java.util.List;
import consulo.content.library.ui.DefaultLibraryRootsComponentDescriptor;
import consulo.diff.old.Util;
import consulo.content.base.SourcesOrderRootType;
import consulo.content.base.BinariesOrderRootType;
import consulo.content.base.DocumentationOrderRootType;
import consulo.localize.LocalizeValue;

/**
 * @author: Fedor.Korotkov
 */
public class HaxeLibraryRootsComponentDescriptor extends LibraryRootsComponentDescriptor {
  @Override
  public OrderRootTypePresentation getRootTypePresentation(OrderRootType type) {
    return DefaultLibraryRootsComponentDescriptor.getDefaultPresentation(type);
  }

  @Override
  public List<? extends RootDetector> getRootDetectors() {
    return Arrays.asList(
      new HaxeLibRootDetector(SourcesOrderRootType.ID, HaxeBundle.message("sources.root.detector.sources.name")),
      new HaxeLibRootDetector(BinariesOrderRootType.ID, HaxeBundle.message("sources.root.detector.classes.name"))
    );
  }

  @Override
  public List<? extends AttachRootButtonDescriptor> createAttachButtons() {
    return List.of(new AttachUrlJavadocDescriptor());
  }

  private static class AttachUrlJavadocDescriptor extends AttachRootButtonDescriptor {
    private AttachUrlJavadocDescriptor() {
      super(DocumentationOrderRootType.ID, ProjectBundle.message(LocalizeValue.localizeTODO("module.libraries.javadoc.url.button")));
    }

    @Override
    public VirtualFile[] selectFiles(JComponent parent,
                                     @Nullable VirtualFile initialSelection,
                                     @Nullable Module contextModule,
                                     LibraryEditor libraryEditor) {
      final VirtualFile vFile = Util.showSpecifyJavadocUrlDialog(parent);
      if (vFile != null) {
        return new VirtualFile[]{vFile};
      }
      return VirtualFile.EMPTY_ARRAY;
    }
  }
}
