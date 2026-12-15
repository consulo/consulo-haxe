package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.execution.debug.icon.ExecutionDebugIconGroup;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.testing.run.HaxeTestRunConfigurations;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.ModuleNode;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.ProjectNode;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.TestRunNode;
import org.jspecify.annotations.Nullable;

/**
 * Tree context menu: runs or debugs the selection's unit tests - directly on the
 * "Run Unit Tests" row, or on a container row through its marked (or
 * convention-suggested) tests build file. Disabled with a hint while the
 * container has no tests file and, for Debug, while the tests build's target
 * has no debug lane.
 */
public final class HaxeUnitTestsAction extends DumbAwareAction implements AnActionWithSyncUpdate {

  private final HaxeToolWindowPanel panel;
  private final boolean debug;

  public HaxeUnitTestsAction(HaxeToolWindowPanel panel, boolean debug) {
    // Consulo: AllIcons.RunConfigurations.TestState.Run -> PlatformIconGroup.actionsExecute()
    super(HaxeBundle.messageValue(debug ? "haxe.toolwindow.node.debug.unit.tests" : "haxe.toolwindow.node.run.unit.tests"),
          LocalizeValue.empty(),
          debug ? ExecutionDebugIconGroup.actionStartdebugger() : PlatformIconGroup.actionsExecute());
    this.panel = panel;
    this.debug = debug;
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    if (project == null) return;
    String buildFilePath = panel.resolveTestsPath(panel.getSelectedUserObject());
    if (buildFilePath == null) return;
    if (debug) {
      HaxeTestRunConfigurations.debug(project, buildFilePath);
    }
    else {
      HaxeTestRunConfigurations.run(project, buildFilePath);
    }
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    Object selection = panel.getSelectedUserObject();
    boolean relevant = selection instanceof TestRunNode || selection instanceof ModuleNode || selection instanceof ProjectNode;
    if (project == null || !relevant) {
      e.getPresentation().setEnabledAndVisible(false);
      return;
    }
    LocalizeValue hint = disabledHint(project, panel.resolveTestsPath(selection));
    e.getPresentation().setVisible(true);
    e.getPresentation().setEnabled(hint.isEmpty());
    // set in BOTH branches: the presentation is reused across selections, so
    // a hint set once would stick to every later, enabled selection
    e.getPresentation().setDescription(hint);
  }

  /** Why the action cannot run: no tests file, or (Debug) a target without a debug lane; empty when it can. */
  private LocalizeValue disabledHint(Project project, @Nullable String buildFilePath) {
    if (buildFilePath == null) return HaxeBundle.messageValue("haxe.toolwindow.run.unit.tests.no.tests.file");
    if (debug && !HaxeTestRunConfigurations.isDebugSupported(project, buildFilePath)) {
      return HaxeBundle.messageValue("haxe.test.debug.unsupported.target");
    }
    return LocalizeValue.empty();
  }

}
