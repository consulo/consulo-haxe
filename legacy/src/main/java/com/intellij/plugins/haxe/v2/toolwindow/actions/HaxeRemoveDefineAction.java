package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowEditors;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.IdeDefineNode;

/** Tree context menu on an IDE define entry: removes it after the same confirmation the Delete key shows. */
public final class HaxeRemoveDefineAction extends HaxeSelectedNodeAction<IdeDefineNode> {

  public HaxeRemoveDefineAction(HaxeToolWindowPanel panel) {
    super(panel, IdeDefineNode.class, HaxeBundle.message("haxe.toolwindow.remove.define"));
  }

  @Override
  protected void perform(Project project, IdeDefineNode define) {
    HaxeToolWindowEditors.confirmAndRemoveDefine(project, define);
  }
}
