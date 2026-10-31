package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.application.AllIcons;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowLaunches;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.EnvCompileCommandNode;

/** Tree context menu on a configured Compile command row: runs it. */
public final class HaxeRunCompileCommandAction extends HaxeSelectedNodeAction<EnvCompileCommandNode> {

  public HaxeRunCompileCommandAction(HaxeToolWindowPanel panel) {
    super(panel, EnvCompileCommandNode.class, HaxeBundle.message("haxe.toolwindow.run.compile.command"), AllIcons.Actions.Compile);
  }

  @Override
  protected boolean applies(EnvCompileCommandNode compileCommand) {
    return compileCommand.command() != null;
  }

  @Override
  protected void perform(Project project, EnvCompileCommandNode compileCommand) {
    HaxeToolWindowLaunches.runCompileCommand(project, compileCommand);
  }
}
