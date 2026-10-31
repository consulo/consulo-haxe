package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.ex.action.AnActionEvent;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

import java.util.List;

/** Formats the file in place through the formatter haxelib. */
public final class HaxeFormatFileAction extends HaxeFileToolAction {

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
    VirtualFile file = haxeFile(e);
    if (file == null) return;
    // the tool rewrites the file on disk behind the editor's back
    Runnable refresh = () -> file.refresh(true, false);
    runFileTool(e, List.of(), refresh);
  }
}
