package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.ex.action.AnActionEvent;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

import java.util.List;

/** Lints the file through the checkstyle haxelib, with the config found up the tree. */
public final class HaxeRunCheckstyleFileAction extends HaxeFileToolAction {

  @Override
  String configName() {
    return HaxeToolConfigs.CHECKSTYLE_CONFIG_NAME;
  }

  @Override
  String toolHaxelib() {
    return HaxeToolConfigs.CHECKSTYLE_HAXELIB;
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    runFileTool(e, List.of(), null);
  }
}
