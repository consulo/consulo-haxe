package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.application.dumb.DumbAware;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.annotation.component.ActionRefAnchor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigDetector;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;

/**
 * The editor's "Haxe Tools" submenu: shown only for a Haxe file with at least
 * one tool config (checkstyle.json / hxformat.json) already detected in scope,
 * so the menu never renders empty and never waits on a search.
 */
@ActionImpl(id = "Haxe.ToolsEditorPopup", children = {
  @ActionRef(type = HaxeFormatFileAction.class),
  @ActionRef(type = HaxeCheckFileFormattingAction.class),
  @ActionRef(type = HaxeShowFormattingDiffAction.class),
  @ActionRef(type = HaxeRunCheckstyleFileAction.class)
}, parents = @ActionParentRef(value = @ActionRef(id = "EditorPopupMenu"), anchor = ActionRefAnchor.LAST))
public final class HaxeToolsEditorGroup extends DefaultActionGroup implements AnActionWithSyncUpdate, DumbAware {

  public HaxeToolsEditorGroup() {
    super(HaxeBundle.messageValue("haxe.tools.group.text"), true);
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = HaxeFileToolAction.haxeFile(e);
    e.getPresentation().setEnabledAndVisible(project != null && file != null && anyToolKnown(project, file));
  }

  private static boolean anyToolKnown(Project project, VirtualFile file) {
    HaxeToolConfigDetector detector = HaxeToolConfigDetector.getInstance(project);
    return detector.knownConfigDirectory(file, HaxeToolConfigs.FORMATTER_CONFIG_NAME) != null
           || detector.knownConfigDirectory(file, HaxeToolConfigs.CHECKSTYLE_CONFIG_NAME) != null;
  }
}
