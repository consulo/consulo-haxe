package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowEditors;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.TargetNode;

/**
 * Tree context menu: opens the target dropdown for a selectable target row
 * (XML/HXP based projects; HXML targets are fixed by the file).
 */
public final class HaxeSelectTargetAction extends HaxeSelectedNodeAction<TargetNode> {

  public HaxeSelectTargetAction(HaxeToolWindowPanel panel) {
    super(panel, TargetNode.class, HaxeBundle.message("haxe.toolwindow.select.target.title"));
  }

  @Override
  protected boolean applies(TargetNode targetNode) {
    return targetNode.selectable();
  }

  @Override
  protected void perform(Project project, TargetNode targetNode) {
    HaxeToolWindowEditors.showTargetPopup(project, targetNode, panel.getSelectionPopupPoint());
  }
}
