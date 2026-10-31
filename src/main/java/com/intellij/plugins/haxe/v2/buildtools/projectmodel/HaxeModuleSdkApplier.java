package com.intellij.plugins.haxe.v2.buildtools.projectmodel;

import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibrarySync;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeEnvironmentStore;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.WriteAction;
import consulo.haxe.module.extension.HaxeMutableModuleExtension;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.project.Project;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

/**
 * Makes the tool window's Environment SDK choice REAL in the project model:
 * the module gets its own SDK dependency, the way a Java module overrides the
 * project SDK. That is what feeds the std roots into the module's resolve
 * scope and satisfies the editor's SDK banner — no Project SDK required, so
 * mixed-language projects keep one SDK per module.
 * <p>
 * Consulo: the SDK is the Haxe module extension's SDK.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeModuleSdkApplier {
  private final Project myProject;

  @Inject
  public HaxeModuleSdkApplier(Project project) {
    myProject = project;
  }

  public static HaxeModuleSdkApplier getInstance(Project project) {
    return project.getInstance(HaxeModuleSdkApplier.class);
  }

  /**
   * A user's SDK choice for one container: stored as its Environment SDK,
   * applied to the module, and the libraries re-resolved - their classpaths
   * come from the chosen SDK's haxelib. A null choice ("Project default")
   * applies the Build Tools default, so the module keeps a real SDK.
   */
  public void chooseSdk(String containerId, @Nullable String sdkName) {
    HaxeEnvironmentStore.getInstance(myProject).setSdkName(containerId, sdkName);
    applyAsync(containerId, HaxeToolPathResolver.effectiveSdkName(myProject, containerId));
    HaxeLibrarySync.sync(myProject, null);
  }

  /** No-op for container ids that are not modules (the project-root container). */
  public void applyAsync(String moduleName, @Nullable String sdkName) {
    Application.get().invokeLater(() -> {
      if (myProject.isDisposed()) return;
      Module module = ModuleManager.getInstance(myProject).findModuleByName(moduleName);
      if (module == null || module.isDisposed()) return;
      WriteAction.run(() -> {
        ModifiableRootModel model = ModuleRootManager.getInstance(module).getModifiableModel();
        HaxeMutableModuleExtension extension = model.getExtensionWithoutCheck(HaxeMutableModuleExtension.class);
        if (extension == null) {
          model.dispose();
          return;
        }
        if (!extension.isEnabled()) {
          extension.setEnabled(true);
          model.addModuleExtensionSdkEntry(extension);
        }
        extension.getInheritableSdk().set(null, sdkName);
        model.commit();
      });
      // UI showing derived state (the tool window's SDK row) refreshes on this
      HaxeBuildEventListener.Events.publisher(myProject).workspaceApplied();
    });
  }
}
