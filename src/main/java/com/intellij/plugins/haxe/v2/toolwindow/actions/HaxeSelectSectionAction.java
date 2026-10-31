package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowEditors;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.SectionNode;

/** Tree context menu: opens the section dropdown for a multi-section hxml's section row. */
public final class HaxeSelectSectionAction extends HaxeSelectedNodeAction<SectionNode> {

  public HaxeSelectSectionAction(HaxeToolWindowPanel panel) {
    super(panel, SectionNode.class, HaxeBundle.message("haxe.toolwindow.select.section.title"));
  }

  @Override
  protected void perform(Project project, SectionNode sectionNode) {
    HaxeToolWindowEditors.showSectionPopup(project, sectionNode, panel.getSelectionPopupPoint());
  }
}
