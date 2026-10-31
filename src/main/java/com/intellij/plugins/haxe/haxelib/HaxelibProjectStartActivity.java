package com.intellij.plugins.haxe.haxelib;

import consulo.application.ApplicationManager;
import consulo.application.ReadAction;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;
import consulo.util.concurrent.coroutine.Continuation;
import consulo.annotation.component.ExtensionImpl;
@CustomLog
@ExtensionImpl
public class HaxelibProjectStartActivity implements ProjectActivity {
  @Nullable
  @Override
  public Object execute(Project project, Continuation<? super Unit> continuation) {
    if (log.isDebugEnabled()) log.debug("Project opened event  for " + project);

    if (!ApplicationManager.getApplication().isUnitTestMode() && hasLegacyHaxeModules(project)) {
      HaxelibProjectUpdater.getInstance().openProject(project);
    }
    return null;
  }

  /**
   * The legacy updater (library sync, auto-import, define detection) only serves
   * HAXE_MODULE-type modules. Plain modules are handled by the v2 build system —
   * running the legacy engine there would fight its library sync and reload
   * tracking.
   */
  static boolean hasLegacyHaxeModules(Project project) {
    return !ReadAction.computeBlocking(() -> HaxeModuleType.getHaxeModules(project)).isEmpty();
  }
}
