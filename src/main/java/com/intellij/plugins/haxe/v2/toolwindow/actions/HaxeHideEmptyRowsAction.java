package com.intellij.plugins.haxe.v2.toolwindow.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.ToggleAction;
import consulo.application.dumb.DumbAware;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowUiState;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowUiState.EmptyRows;

/** Toolbar filter toggle hiding one kind of empty row: modules with nothing in them, or grouping and value rows with nothing to show. */
public final class HaxeHideEmptyRowsAction extends ToggleAction implements DumbAware {

  private final EmptyRows rows;
  private final Runnable refresh;

  public HaxeHideEmptyRowsAction(EmptyRows rows, Runnable refresh) {
    super(HaxeBundle.message(rows == EmptyRows.MODULES ? "haxe.toolwindow.hide.empty.modules" : "haxe.toolwindow.hide.empty.nodes"));
    this.rows = rows;
    this.refresh = refresh;
  }

  @Override
  public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.BGT;
  }

  @Override
  public boolean isSelected(AnActionEvent e) {
    Project project = e.getProject();
    return project != null && HaxeToolWindowUiState.getInstance(project).isHiding(rows);
  }

  @Override
  public void setSelected(AnActionEvent e, boolean state) {
    Project project = e.getProject();
    if (project == null) return;
    HaxeToolWindowUiState.getInstance(project).setHiding(rows, state);
    refresh.run();
  }
}
