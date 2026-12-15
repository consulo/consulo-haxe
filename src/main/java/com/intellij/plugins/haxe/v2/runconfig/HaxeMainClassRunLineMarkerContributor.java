package com.intellij.plugins.haxe.v2.runconfig;

import consulo.execution.debug.icon.ExecutionDebugIconGroup;
import consulo.execution.icon.ExecutionIconGroup;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.execution.executor.Executor;
import consulo.language.Language;
import consulo.localize.LocalizeValue;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.execution.lineMarker.RunLineMarkerContributor;
import consulo.application.AllIcons;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeIdentifier;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.v2.runconfig.HaxeMainClassLaunches.MainLaunch;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Run and Debug gutter marks on the class a build starts from: on its
 * {@code static function main()}, else on the class name (a Lime main class
 * has no main; Lime's generated {@code ApplicationMain} constructs it). A Run
 * entry per build file and launch kind ({@link HaxeMainClassLaunches}), plus
 * a Debug entry where the target has a debug lane, each starting that build's
 * Build &amp; run configuration, whose
 * before-launch step compiles the build.
 */
@ExtensionImpl
public final class HaxeMainClassRunLineMarkerContributor extends RunLineMarkerContributor {

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @RequiredReadAction
  @Override
  public @Nullable Info getInfo(PsiElement element) {
    if (element.getFirstChild() != null) return null; // leaves only, per the contributor contract
    if (!(element.getParent() instanceof HaxeIdentifier identifier)) return null;
    if (!(identifier.getParent() instanceof HaxeComponentName componentName)) return null;

    HaxeClass mainClass = markedClass(componentName.getParent());
    if (mainClass == null) return null;
    List<MainLaunch> launches = HaxeMainClassLaunches.launchesOf(mainClass);
    return launches.isEmpty() ? null : info(mainClass, launches);
  }

  /** The class a declaration's mark stands for: its static main's class, or a class without one; null for anything else. */
  @Nullable
  private static HaxeClass markedClass(@Nullable PsiElement declaration) {
    return switch (declaration) {
      case HaxeClass haxeClass when staticMainOf(haxeClass) == null -> haxeClass;
      case HaxeMethod method when method.getModel().isStaticMain() -> PsiTreeUtil.getParentOfType(method, HaxeClass.class);
      case null, default -> null;
    };
  }

  @Nullable
  private static HaxeMethod staticMainOf(HaxeClass haxeClass) {
    for (HaxeMethod method : haxeClass.getHaxeMethodsSelf(null)) {
      if (method.getModel().isStaticMain()) return method;
    }
    return null;
  }

  private static Info info(HaxeClass mainClass, List<MainLaunch> launches) {
    List<AnAction> actions = new ArrayList<>();
    for (MainLaunch launch : launches) {
      actions.add(new LaunchAction(launch, false));
      if (HaxeDebugSupport.supportsProgramDebug(launch.kind().target())) {
        actions.add(new LaunchAction(launch, true));
      }
    }
    // TODO: no Profile entries yet; the tool window's Build & run row offers them through the profiler executors
    AnAction[] actionArray = actions.toArray(AnAction.EMPTY_ARRAY);
    String tooltip = HaxeBundle.message("haxe.main.gutter.tooltip", mainClass.getName());
    return new Info(ExecutionIconGroup.gutterRun(), ignored -> tooltip, actionArray);
  }

  /** One gutter popup entry: runs (or debugs) a build's output through its Build &amp; run configuration. */
  private static final class LaunchAction extends AnAction {
    private final MainLaunch launch;
    private final boolean debug;

    LaunchAction(MainLaunch launch, boolean debug) {
      super(label(launch, debug), LocalizeValue.empty(), debug ? ExecutionDebugIconGroup.actionStartdebugger() : AllIcons.Actions.Execute);
      this.launch = launch;
      this.debug = debug;
    }

    private static LocalizeValue label(MainLaunch launch, boolean debug) {
      String configurationName = launch.kind().configurationName(launch.buildFile().file().getName());
      return HaxeBundle.messageValue(debug ? "haxe.main.gutter.debug" : "haxe.main.gutter.run", configurationName);
    }

    @RequiredUIAccess
    @Override
    public void actionPerformed(AnActionEvent e) {
      Project project = e.getData(Project.KEY);
      if (project == null) return;
      Executor executor = debug
                          ? DefaultDebugExecutor.getDebugExecutorInstance()
                          : DefaultRunExecutor.getRunExecutorInstance();
      HaxeProgramLaunches.launchBuildAndRun(project, launch.buildFile(), launch.kind(), launch.targetOutput(), executor);
    }

  }
}
