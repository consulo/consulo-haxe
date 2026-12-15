package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.annotation.RequiredUIAccess;
import consulo.annotation.component.ActionImpl;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.ui.ex.action.AnActionEvent;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

import java.util.List;

/** Checks the file's formatting through the formatter haxelib without writing. */
@ActionImpl(id = "Haxe.Tools.CheckFileFormatting")
public final class HaxeCheckFileFormattingAction extends HaxeFileToolAction {

  public HaxeCheckFileFormattingAction() {
    super(HaxeBundle.messageValue("haxe.tools.check.formatting.text"), HaxeBundle.messageValue("haxe.tools.check.formatting.description"));
  }


  @Override
  String configName() {
    return HaxeToolConfigs.FORMATTER_CONFIG_NAME;
  }

  @Override
  String toolHaxelib() {
    return HaxeToolConfigs.FORMATTER_HAXELIB;
  }

  @RequiredUIAccess
  @Override
  public void actionPerformed(AnActionEvent e) {
    runFileTool(e, List.of("--check"), null);
  }
}
