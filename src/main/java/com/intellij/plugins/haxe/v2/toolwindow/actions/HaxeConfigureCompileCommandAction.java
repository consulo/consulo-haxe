package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowEditors;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.EnvCompileCommandNode;

/** Tree context menu on the Compile command row: opens its configuration dialog. */
public final class HaxeConfigureCompileCommandAction extends HaxeSelectedNodeAction<EnvCompileCommandNode> {

  public HaxeConfigureCompileCommandAction(HaxeToolWindowPanel panel) {
    super(panel, EnvCompileCommandNode.class, HaxeBundle.message("haxe.toolwindow.configure.compile.command"));
  }

  @Override
  protected void perform(Project project, EnvCompileCommandNode compileCommand) {
    HaxeToolWindowEditors.configureCompileCommand(project, compileCommand);
  }
}
