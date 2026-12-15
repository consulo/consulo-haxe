/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2015 AS3Boyan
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
package com.intellij.plugins.haxe.util;

import consulo.haxe.module.extension.HaxeModuleExtension;
import consulo.language.util.ModuleUtilCore;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.project.Project;
import consulo.content.bundle.Sdk;
import consulo.module.content.layer.orderEntry.LibraryOrderEntry;
import consulo.module.content.layer.orderEntry.ModuleExtensionWithSdkOrderEntry;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.orderEntry.OrderEntry;
import consulo.content.OrderRootType;
import consulo.module.content.ProjectRootManager;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiFileSystemItem;
import org.jspecify.annotations.Nullable;

import java.util.*;
import consulo.content.base.BinariesOrderRootType;

public class PsiFileUtils {

  static public String getListPath(List<PsiFileSystemItem> range) {
    StringBuilder out = new StringBuilder();
    for (PsiFileSystemItem item : range) {
      if (out.length() != 0) out.append("/");
      out.append(item.getName());
    }
    return out.toString();
  }

  static public List<PsiFileSystemItem> getRange(PsiFileSystemItem from, PsiFileSystemItem to) {
    LinkedList<PsiFileSystemItem> items = new LinkedList<PsiFileSystemItem>();
    PsiFileSystemItem current = to;
    while (current != null) {
      items.addFirst(current);
      if (current == from) break;
      current = current.getParent();
    }
    return items;
  }

  @Nullable
  static public PsiFileSystemItem findRoot(PsiFileSystemItem file) {
    //HaxelibModuleManager
    Project project = file.getProject();
    Module[] modules = ModuleManager.getInstance(project).getModules();
    List<VirtualFile> roots = new ArrayList<VirtualFile>();
    for (Module module : modules) {
      Sdk sdk = ModuleUtilCore.getSdk(module, HaxeModuleExtension.class);
      if (null != sdk) {
        roots.addAll(Arrays.asList(sdk.getRootProvider().getFiles(BinariesOrderRootType.ID)));
      }
      // issue #387: add roots from external libraries. Skipping non-library
      // entries loses nothing: module-source entries answer empty for CLASSES
      // (source roots come from getContentSourceRoots below), and a
      // module-dependency entry only re-exports library roots of another
      // project module - this loop visits every module and collects those
      // directly.
      for (OrderEntry entry : ModuleRootManager.getInstance(module).getOrderEntries()) {
        if (entry instanceof LibraryOrderEntry || entry instanceof ModuleExtensionWithSdkOrderEntry) {
          Collections.addAll(roots, entry.getFiles(BinariesOrderRootType.ID));
        }
      }
    }
    roots.addAll(Arrays.asList(ProjectRootManager.getInstance(project).getContentSourceRoots()));

    PsiFileSystemItem current = file;
    while (current != null) {
      for (VirtualFile root : roots) {
        String rootCanonicalPath = root.getCanonicalPath();
        String currentCanonicalPath = current.getVirtualFile().getCanonicalPath();

        if (rootCanonicalPath != null && currentCanonicalPath != null && currentCanonicalPath.equals(rootCanonicalPath)) {
          return current;
        }
      }
      current = current.getParent();
    }
    return null;
  }

  static public String getDirectoryPath(PsiDirectory dir) {
    StringBuilder out = new StringBuilder();
    while (dir != null) {
      if (out.length() != 0) out.insert(0, "/");
      out.insert(0, dir.getName());
      dir = dir.getParent();
    }
    return out.toString();
  }
}

