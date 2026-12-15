package com.intellij.plugins.haxe.v2.buildtools.projectmodel;

import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeEnvironmentStore;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.WriteAction;
import consulo.module.ModifiableModuleModel;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Creates and removes plain v2 modules from the Haxe tool window: a project
 * subfolder holding a haxe project becomes a real module (content root = the
 * folder), which is what makes it a container in the tree with its own SDK,
 * language level, build files and resolve scope. Nesting is fine — the
 * platform assigns files to the INNERMOST content root, so the folder
 * automatically leaves its parent module. Removal deletes only the module;
 * files on disk stay.
 * <p>
 * Consulo: the module model and root models instead of the workspace model.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeModuleWorkspace {
  private final Project myProject;

  @Inject
  public HaxeModuleWorkspace(Project project) {
    myProject = project;
  }

  public static HaxeModuleWorkspace getInstance(Project project) {
    return project.getInstance(HaxeModuleWorkspace.class);
  }

  /** Registers {@code directory} as a module named after it. No-op when the name is taken. */
  public void addModuleAsync(VirtualFile directory) {
    String name = directory.getName();
    Application.get().invokeLater(() -> {
      if (myProject.isDisposed() || !directory.isValid()) return;
      WriteAction.run(() -> {
        ModifiableModuleModel moduleModel = ModuleManager.getInstance(myProject).getModifiableModel();
        if (moduleModel.findModuleByName(name) != null) {
          moduleModel.dispose();
          return;
        }
        Module module = moduleModel.newModule(name, directory.getPath());
        moduleModel.commit();

        ModifiableRootModel rootModel = ModuleRootManager.getInstance(module).getModifiableModel();
        rootModel.addContentEntry(directory);
        rootModel.commit();
      });
      // same first-open setup fresh projects get: source roots from the
      // module's build files, and its effective SDK applied to the module
      HaxeSourceRootsInitializer.initialize(myProject, () -> {
        String sdkName = HaxeToolPathResolver.effectiveSdkName(myProject, name);
        if (sdkName != null) {
          HaxeModuleSdkApplier.getInstance(myProject).applyAsync(name, sdkName);
        }
        fireChanged();
      });
    });
  }

  /** Removes the module (files stay on disk) and drops its v2 per-container state. */
  public void removeModuleAsync(String moduleName) {
    Application.get().invokeLater(() -> {
      if (myProject.isDisposed()) return;
      WriteAction.run(() -> {
        ModifiableModuleModel moduleModel = ModuleManager.getInstance(myProject).getModifiableModel();
        Module module = moduleModel.findModuleByName(moduleName);
        if (module == null) {
          moduleModel.dispose();
          return;
        }
        moduleModel.disposeModule(module);
        moduleModel.commit();
      });
      HaxeEnvironmentStore.getInstance(myProject).clearContainer(moduleName);
      fireChanged();
    });
  }

  private void fireChanged() {
    if (!myProject.isDisposed()) {
      HaxeBuildEventListener.Events.publisher(myProject).workspaceApplied();
    }
  }
}
