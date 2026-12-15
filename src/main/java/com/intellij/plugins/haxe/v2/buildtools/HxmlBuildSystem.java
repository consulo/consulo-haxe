package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.Project;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.config.HaxeTarget;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions.Debugger;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Plain hxml builds: a build action, plus Clean for a C++ build; the target read from the selected section. */
final class HxmlBuildSystem implements HaxeBuildSystem {
  static final HxmlBuildSystem INSTANCE = new HxmlBuildSystem();

  private HxmlBuildSystem() {
  }

  @Override
  public String defaultBuildActionName() {
    return HxmlProjects.BUILD_ACTION;
  }

  @Override
  public List<String> defaultActionNames() {
    return List.of(HxmlProjects.BUILD_ACTION);
  }

  @Override
  public List<String> actionNames(Project project, HaxeBuildFile buildFile) {
    return HxmlProjects.cppOutput(project, buildFile) != null
           ? List.of(HxmlProjects.BUILD_ACTION, HxmlProjects.CLEAN_ACTION)
           : defaultActionNames();
  }

  @Override
  public @Nullable List<String> actionCommand(Project project, @Nullable String environmentSdk,
                                              HaxeBuildFile buildFile, String actionName) {
    return switch (actionName) {
      case HxmlProjects.BUILD_ACTION -> HxmlProjects.buildCommand(project, environmentSdk, buildFile.file());
      case HxmlProjects.CLEAN_ACTION -> cleanCommand(project, environmentSdk, buildFile);
      default -> null;
    };
  }

  @Override
  public @Nullable String actionWorkDirectory(Project project, HaxeBuildFile buildFile, String actionName) {
    if (!HxmlProjects.CLEAN_ACTION.equals(actionName)) return null;
    String cppOutput = HxmlProjects.cppOutput(project, buildFile);
    return cppOutput == null ? null : HaxeBuildWorkDirectories.resolve(project, buildFile.file(), cppOutput).toString();
  }

  @Override
  public String presentableCommand(Project project, HaxeBuildFile buildFile, String actionName) {
    if (HxmlProjects.CLEAN_ACTION.equals(actionName)) {
      return "hxcpp clean " + StringUtil.notNullize(HxmlProjects.cppOutput(project, buildFile));
    }
    return "haxe " + buildFile.file().getName();
  }

  /** hxcpp's clean, while the selected section still builds C++. */
  @Nullable
  private static List<String> cleanCommand(Project project, @Nullable String environmentSdk, HaxeBuildFile buildFile) {
    if (HxmlProjects.cppOutput(project, buildFile) == null) return null;
    return HxmlProjects.cleanCommand(project, environmentSdk);
  }

  @Override
  public @Nullable HaxeTarget launchTarget(Project project, HaxeBuildFile buildFile) {
    return HaxeBuildSections.inspectSelected(project, buildFile).target();
  }

  @Override
  public @Nullable List<String> debugCompileAdditions(Project project, HaxeBuildFile buildFile,
                                                      Debugger debugger) {
    HaxeTarget target = launchTarget(project, buildFile);
    return target != null ? HaxeDebugAdditions.forTarget(target, debugger) : null;
  }
}
