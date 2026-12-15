package com.intellij.plugins.haxe.v2;

import com.intellij.plugins.haxe.util.HaxeModuleDetection;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildFilesProjectAware;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectSync;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibrarySync;
import com.intellij.plugins.haxe.v2.buildtools.projectmodel.HaxeModuleSdkApplier;
import com.intellij.plugins.haxe.v2.buildtools.projectmodel.HaxeSourceRootsInitializer;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerCaches;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.externalSystem.autoimport.ExternalSystemProjectTracker;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.project.Project;
import consulo.project.startup.PostStartupActivity;
import consulo.ui.UIAccess;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers the v2 build file watcher so changed hxml/project.xml files show the
 * platform's floating "reload" icon, wired to the v2 sync pipeline. Also gives
 * freshly opened folders their initial setup: source/excluded roots from the
 * build files they contain, and — when the choice is unambiguous — the active
 * build file. Every open of a trusted project syncs its libraries.
 * <p>
 * Consulo: a post-startup activity on the EDT; the smart-mode reads run as
 * non-blocking read actions instead of suspending.
 */
@ExtensionImpl
public final class HaxeV2ProjectActivity implements PostStartupActivity {

  @Override
  public void runActivity(Project project, UIAccess uiAccess) {
    HaxeBuildFilesProjectAware projectAware = new HaxeBuildFilesProjectAware(project);
    ExternalSystemProjectTracker tracker = ExternalSystemProjectTracker.getInstance(project);
    tracker.register(projectAware);
    tracker.activate(projectAware.getProjectId());

    // Consulo: upstream awaits each step in turn; the same order is kept through callbacks
    HaxeSourceRootsInitializer.initialize(project, () -> applyEffectiveSdks(project, () -> syncLibrariesWhenTrusted(project)));
    rehydrateWhenTrusted(project);
  }

  /**
   * The library list is saved with the project, but what a library sync
   * derives beside it (library defines, the dependency graph, external
   * classpaths) lives for the session only, so every open derives it again.
   * An untrusted project waits for trust instead (see rehydrateWhenTrusted).
   */
  private static void syncLibrariesWhenTrusted(Project project) {
    if (!HaxeProjectTrust.isTrusted(project)) return;
    HaxeLibrarySync.sync(project, null);
  }

  /**
   * An untrusted project opens with every project-code-executing evaluation
   * skipped (see HaxeProjectTrust); granting trust re-runs the same
   * re-hydration the reload icon does, so the project springs to life
   * without a reopen.
   */
  private static void rehydrateWhenTrusted(Project project) {
    HaxeProjectTrust.whenTrusted(project, () -> HaxeProjectSync.sync(project, () -> {
      HaxeCompilerCaches.clearAndRehighlight(project, "haxe: project trusted");
    }));
  }

  /**
   * Every haxe module's EFFECTIVE SDK (environment override, else the Build
   * Tools default) becomes a real module SDK dependency — resolution reads
   * only the project model, so an unapplied choice is a broken resolve scope.
   * Non-haxe modules (a Java module in a mixed project) are never touched.
   */
  private static void applyEffectiveSdks(Project project, Runnable onApplied) {
    HaxeModuleSdkApplier applier = HaxeModuleSdkApplier.getInstance(project);
    ReadAction.nonBlocking(() -> effectiveSdksByModule(project))
      .inSmartMode(project)
      .expireWhen(project::isDisposed)
      .finishOnUiThread(Application::getDefaultModalityState, effectiveByModule -> {
        effectiveByModule.forEach((moduleName, sdkName) -> {
          if (sdkName != null) {
            applier.applyAsync(moduleName, sdkName);
          }
        });
        onApplied.run();
      })
      .submitDefault();
  }

  private static Map<String, @Nullable String> effectiveSdksByModule(Project project) {
    Map<String, @Nullable String> effectiveByModule = new LinkedHashMap<>();
    for (Module module : ModuleManager.getInstance(project).getModules()) {
      if (HaxeModuleDetection.isHaxeModule(module)) {
        effectiveByModule.put(module.getName(), HaxeToolPathResolver.effectiveSdkName(project, module.getName()));
      }
    }
    return effectiveByModule;
  }
}
