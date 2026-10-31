package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.Project;
import com.intellij.plugins.haxe.config.HaxeTarget;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions.Debugger;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Plain hxp scripts: they generate their compiler arguments in code, so nothing is derived statically. */
final class HxpScriptBuildSystem implements HaxeBuildSystem {
  static final HxpScriptBuildSystem INSTANCE = new HxpScriptBuildSystem();

  private HxpScriptBuildSystem() {
  }

  @Override
  public String defaultBuildActionName() {
    return HxpScriptProjects.BUILD_ACTION;
  }

  @Override
  public List<String> defaultActionNames() {
    return List.of(HxpScriptProjects.BUILD_ACTION);
  }

  @Override
  public @Nullable List<String> actionCommand(Project project, @Nullable String environmentSdk,
                                              HaxeBuildFile buildFile, String actionName) {
    if (!HxpScriptProjects.BUILD_ACTION.equals(actionName)) return null;
    return HxpScriptProjects.buildCommand(project, environmentSdk, buildFile.file());
  }

  @Override
  public String presentableCommand(Project project, HaxeBuildFile buildFile, String actionName) {
    return "hxp " + buildFile.file().getName();
  }

  @Override
  public @Nullable HaxeTarget launchTarget(Project project, HaxeBuildFile buildFile) {
    return null;
  }

  @Override
  public @Nullable List<String> debugCompileAdditions(Project project, HaxeBuildFile buildFile,
                                                      Debugger debugger) {
    return null;
  }
}
