package com.intellij.plugins.haxe.haxelib;

import consulo.application.ApplicationManager;
import consulo.application.ReadAction;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ExtensionImpl;
import consulo.project.startup.PostStartupActivity;
import consulo.ui.UIAccess;
@CustomLog
@ExtensionImpl
public class HaxelibProjectStartActivity implements PostStartupActivity {
  @Override
  public void runActivity(Project project, UIAccess uiAccess) {
    if (log.isDebugEnabled()) log.debug("Project opened event  for " + project);

    if (!ApplicationManager.getApplication().isUnitTestMode() && hasLegacyHaxeModules(project)) {
      HaxelibProjectUpdater.getInstance().openProject(project);
    }
  }

  /**
   * The legacy updater (library sync, auto-import, define detection) only serves
   * HAXE_MODULE-type modules. Plain modules are handled by the v2 build system —
   * running the legacy engine there would fight its library sync and reload
   * tracking.
   */
  static boolean hasLegacyHaxeModules(Project project) {
    return !ReadAction.compute(() -> HaxeModuleType.getHaxeModules(project)).isEmpty();
  }
}
