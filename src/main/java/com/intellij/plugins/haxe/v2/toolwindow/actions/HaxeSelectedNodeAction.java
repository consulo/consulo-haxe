package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import org.jspecify.annotations.Nullable;

import consulo.ui.image.Image;

/**
 * A tree context-menu action on one kind of selected row. It is shown and
 * enabled only while the selection is that kind and {@link #applies} to it,
 * and runs on the EDT, as every read of the selection must.
 */
abstract class HaxeSelectedNodeAction<N> extends DumbAwareAction implements AnActionWithSyncUpdate {
  protected final HaxeToolWindowPanel panel;
  private final Class<N> nodeType;

  protected HaxeSelectedNodeAction(HaxeToolWindowPanel panel, Class<N> nodeType, @Nullable String text) {
    this(panel, nodeType, text, null);
  }

  protected HaxeSelectedNodeAction(HaxeToolWindowPanel panel,
                                   Class<N> nodeType,
                                   @Nullable String text,
                                   @Nullable Image icon) {
    super(text, null, icon);
    this.panel = panel;
    this.nodeType = nodeType;
  }

  /** Whether the action applies to the selected row of its kind; every row by default. */
  protected boolean applies(N node) {
    return true;
  }

  protected abstract void perform(Project project, N node);

  /** The selection the action reads: the selected row itself; an action on a row's ancestor reads that instead. */
  @Nullable
  protected Object selection() {
    return panel.getSelectedUserObject();
  }

  /** The selected row when it is of the action's kind and the action applies to it. */
  @Nullable
  protected final N selectedNode() {
    Object selected = selection();
    if (!nodeType.isInstance(selected)) return null;
    N node = nodeType.cast(selected);
    return applies(node) ? node : null;
  }

  @Override
  public final void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    N node = selectedNode();
    if (project == null || node == null) return;
    perform(project, node);
  }

  @Override
  public void update(AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(selectedNode() != null);
  }

  @Override
  public final ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.EDT;
  }
}
