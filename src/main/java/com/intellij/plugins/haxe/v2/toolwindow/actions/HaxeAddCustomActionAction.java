package com.intellij.plugins.haxe.v2.toolwindow.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeCustomActionsStore;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.ActionNode;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.ActionsGroupNode;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.BuildFileRow;
import com.intellij.plugins.haxe.v2.toolwindow.ui.HaxeCustomActionDialog;
import org.jspecify.annotations.Nullable;

/**
 * Tree context menu on the Actions group (or an action row): creates a custom action.
 */
public final class HaxeAddCustomActionAction extends DumbAwareAction {

  private final HaxeToolWindowPanel panel;

  public HaxeAddCustomActionAction(HaxeToolWindowPanel panel) {
    super(HaxeBundle.message("haxe.toolwindow.add.action"));
    this.panel = panel;
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getProject();
    String ownerId = selectedOwnerId();
    BuildFileRow row = panel.getSelectedBuildFileRowAncestor();
    if (project == null || ownerId == null || row == null) return;

    HaxeCustomActionDialog dialog = HaxeCustomActionDialog.forAction(project, row.buildFile(), selectedLaunchOutput(), null);
    if (dialog.showAndGet()) {
      HaxeCustomActionsStore.getInstance(project).addAction(ownerId, dialog.getAction());
    }
  }

  @Override
  public void update(AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(selectedOwnerId() != null);
  }

  @Nullable
  private String selectedOwnerId() {
    return switch (panel.getSelectedUserObject()) {
      case ActionsGroupNode actionsGroup -> actionsGroup.ownerId();
      case ActionNode actionNode -> actionNode.ownerId();
      case null, default -> null;
    };
  }

  /** What a launching action under the selected row would run; the dialog derives its defaults from it. */
  @Nullable
  private String selectedLaunchOutput() {
    return switch (panel.getSelectedUserObject()) {
      case ActionsGroupNode actionsGroup -> actionsGroup.launchOutput();
      case ActionNode actionNode -> actionNode.launchOutput();
      case null, default -> null;
    };
  }

  @Override
  public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.EDT;
  }
}
