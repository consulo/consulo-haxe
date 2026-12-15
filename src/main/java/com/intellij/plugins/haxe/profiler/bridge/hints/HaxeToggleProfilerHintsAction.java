package com.intellij.plugins.haxe.profiler.bridge.hints;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.annotation.component.ActionRefAnchor;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.ui.ex.action.IdeActions;
import consulo.virtualFileSystem.VirtualFile;

/**
 * The editor-gutter popup entry that shows or hides the Haxe gutter time
 * chips — the counterpart of the Java line profiler's "Hide Performance
 * Hints". Appears only on files the active capture has times for; the
 * choice persists across captures and sessions.
 */
@ActionImpl(id = "Haxe.Profiler.ToggleHints",
  parents = @ActionParentRef(value = @ActionRef(id = IdeActions.GROUP_EDITOR_GUTTER), anchor = ActionRefAnchor.FIRST))
public class HaxeToggleProfilerHintsAction extends DumbAwareAction implements AnActionWithSyncUpdate {

  public HaxeToggleProfilerHintsAction() {
    super(HaxeProfilerBundle.messageValue("haxe.profiler.hints.hide"));
  }

  @Override
  public void update(AnActionEvent event) {
    Project project = event.getData(Project.KEY);
    VirtualFile file = event.getData(VirtualFile.KEY);
    HaxeIuPerformanceHints hints = HaxeIuPerformanceHints.getInstance();
    boolean applicable = project != null && file != null && hints.hasHintsFor(project, file);
    event.getPresentation().setEnabledAndVisible(applicable);
    if (applicable) {
      String key = HaxeIuPerformanceHints.hintsVisible() ? "haxe.profiler.hints.hide" : "haxe.profiler.hints.show";
      event.getPresentation().setText(HaxeProfilerBundle.messageValue(key));
    }
  }

  @RequiredUIAccess
  @Override
  public void actionPerformed(AnActionEvent event) {
    HaxeIuPerformanceHints hints = HaxeIuPerformanceHints.getInstance();
    HaxeIuPerformanceHints.setHintsVisible(!HaxeIuPerformanceHints.hintsVisible());
    hints.applyHintsVisibility();
  }
}
