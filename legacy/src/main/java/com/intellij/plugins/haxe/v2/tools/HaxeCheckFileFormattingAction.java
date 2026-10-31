package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.ex.action.AnActionEvent;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

import java.util.List;

/** Checks the file's formatting through the formatter haxelib without writing. */
public final class HaxeCheckFileFormattingAction extends HaxeFileToolAction {

  @Override
  String configName() {
    return HaxeToolConfigs.FORMATTER_CONFIG_NAME;
  }

  @Override
  String toolHaxelib() {
    return HaxeToolConfigs.FORMATTER_HAXELIB;
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    runFileTool(e, List.of("--check"), null);
  }
}
