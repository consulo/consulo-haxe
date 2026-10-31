package com.intellij.plugins.haxe.v2.tools;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.application.dumb.DumbAware;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigDetector;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

/**
 * The editor's "Haxe Tools" submenu: shown only for a Haxe file with at least
 * one tool config (checkstyle.json / hxformat.json) already detected in scope,
 * so the menu never renders empty and never waits on a search.
 */
public final class HaxeToolsEditorGroup extends DefaultActionGroup implements DumbAware {

  @Override
  public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.BGT;
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getProject();
    VirtualFile file = HaxeFileToolAction.haxeFile(e);
    e.getPresentation().setEnabledAndVisible(project != null && file != null && anyToolKnown(project, file));
  }

  private static boolean anyToolKnown(Project project, VirtualFile file) {
    HaxeToolConfigDetector detector = HaxeToolConfigDetector.getInstance(project);
    return detector.knownConfigDirectory(file, HaxeToolConfigs.FORMATTER_CONFIG_NAME) != null
           || detector.knownConfigDirectory(file, HaxeToolConfigs.CHECKSTYLE_CONFIG_NAME) != null;
  }
}
