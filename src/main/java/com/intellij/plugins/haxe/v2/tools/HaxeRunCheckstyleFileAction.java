package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.annotation.RequiredUIAccess;
import consulo.annotation.component.ActionImpl;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.ui.ex.action.AnActionEvent;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

import java.util.List;

/** Lints the file through the checkstyle haxelib, with the config found up the tree. */
@ActionImpl(id = "Haxe.Tools.RunCheckstyleFile")
public final class HaxeRunCheckstyleFileAction extends HaxeFileToolAction {

  public HaxeRunCheckstyleFileAction() {
    super(HaxeBundle.messageValue("haxe.tools.run.checkstyle.text"), HaxeBundle.messageValue("haxe.tools.run.checkstyle.description"));
  }


  @Override
  String configName() {
    return HaxeToolConfigs.CHECKSTYLE_CONFIG_NAME;
  }

  @Override
  String toolHaxelib() {
    return HaxeToolConfigs.CHECKSTYLE_HAXELIB;
  }

  @RequiredUIAccess
  @Override
  public void actionPerformed(AnActionEvent e) {
    runFileTool(e, List.of(), null);
  }
}
