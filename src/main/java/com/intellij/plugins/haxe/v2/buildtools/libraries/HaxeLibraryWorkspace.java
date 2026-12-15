package com.intellij.plugins.haxe.v2.buildtools.libraries;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.WriteAction;
import consulo.content.base.BinariesOrderRootType;
import consulo.content.base.SourcesOrderRootType;
import consulo.content.library.Library;
import consulo.content.library.LibraryTable;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.module.content.layer.orderEntry.DependencyScope;
import consulo.module.content.layer.orderEntry.LibraryOrderEntry;
import consulo.module.content.layer.orderEntry.OrderEntry;
import consulo.project.Project;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Applies resolved haxelib classpaths to the project model: one module-level
 * library per haxelib (managed-name prefixed) plus the owning module's
 * dependency on it.
 * <p>
 * Consulo: module library tables of the root models instead of the workspace model.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeLibraryWorkspace {
  private final Project myProject;

  @Inject
  public HaxeLibraryWorkspace(Project project) {
    myProject = project;
  }

  public static HaxeLibraryWorkspace getInstance(Project project) {
    return project.getInstance(HaxeLibraryWorkspace.class);
  }

  /**
   * Replaces every module's managed "haxelib: *" libraries with its resolved
   * name→classpaths set. {@code onFinished} runs on the EDT afterwards.
   */
  public void applyAllAsync(Map<String, Map<String, List<String>>> resolvedByModuleName, @Nullable Runnable onFinished) {
    Application.get().invokeLater(() -> {
      if (myProject.isDisposed()) return;
      WriteAction.run(() -> resolvedByModuleName.forEach(this::applyModule));
      if (onFinished != null) {
        onFinished.run();
      }
    });
  }

  private void applyModule(String moduleName, Map<String, List<String>> libraries) {
    Module module = ModuleManager.getInstance(myProject).findModuleByName(moduleName);
    if (module == null || module.isDisposed()) return;

    ModifiableRootModel model = ModuleRootManager.getInstance(module).getModifiableModel();
    LibraryTable.ModifiableModel tableModel = model.getModuleLibraryTable().getModifiableModel();
    try {
      // stale managed libraries: removing a module library also drops the module's dependency on it
      for (Library library : tableModel.getLibraries()) {
        String name = library.getName();
        if (name != null && name.startsWith(HaxeLibrarySync.MANAGED_PREFIX)) {
          tableModel.removeLibrary(library);
        }
      }

      libraries.forEach((name, classpaths) -> {
        Library library = tableModel.createLibrary(name);
        Library.ModifiableModel libraryModel = library.getModifiableModel();
        for (String classpath : classpaths) {
          String url = VirtualFileUtil.pathToUrl(FileUtil.toSystemIndependentName(classpath));
          libraryModel.addRoot(url, BinariesOrderRootType.ID);
          libraryModel.addRoot(url, SourcesOrderRootType.ID);
        }
        libraryModel.commit();
      });

      tableModel.commit();
      for (OrderEntry orderEntry : model.getOrderEntries()) {
        if (!(orderEntry instanceof LibraryOrderEntry entry)) continue;
        String name = entry.getLibraryName();
        if (name != null && name.startsWith(HaxeLibrarySync.MANAGED_PREFIX)) {
          entry.setExported(false);
          entry.setScope(DependencyScope.COMPILE);
        }
      }
      model.commit();
      model = null;
    }
    finally {
      // Consulo: an uncommitted library table model is dropped with the root model
      if (model != null) {
        model.dispose();
      }
    }
  }
}
