package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.ui.NotificationType;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.application.progress.ProgressIndicator;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCommandNotifications;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxelibInstaller;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxelibMutations;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.LibraryNode;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Tree context menu on a Libraries group with missing entries: installs every
 * missing library sequentially, then syncs and refreshes once.
 */
public final class HaxeInstallAllMissingLibrariesAction extends DumbAwareAction {

  private final HaxeToolWindowPanel panel;

  public HaxeInstallAllMissingLibrariesAction(HaxeToolWindowPanel panel) {
    super(HaxeBundle.message("haxe.toolwindow.install.all.missing"));
    this.panel = panel;
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getProject();
    List<LibraryNode> missing = panel.getSelectedGroupMissingLibraries();
    if (project != null && !missing.isEmpty()) {
      installAllInBackground(project, missing);
    }
  }

  @Override
  public void update(AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(!panel.getSelectedGroupMissingLibraries().isEmpty());
  }

  @Override
  public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.EDT;
  }

  private static void installAllInBackground(Project project, List<LibraryNode> missing) {
    String progressTitle = HaxeBundle.message("haxe.toolwindow.install.all.missing.progress");
    HaxelibMutations.queue(project, progressTitle, progressTitle, indicator -> installAll(project, missing, indicator), null);
  }

  /**
   * Installs the libraries one by one, notifying each failure as it happens.
   * When any library installed, the summary is notified here and the result
   * is null, so the library sync follows; when none did, the result is the
   * failed names, which the mutation flow reports as its failure.
   */
  @Nullable
  private static String installAll(Project project, List<LibraryNode> missing, ProgressIndicator indicator) {
    List<String> failed = new ArrayList<>();
    for (LibraryNode library : missing) {
      indicator.checkCanceled();
      indicator.setText(HaxeBundle.message("haxe.toolwindow.install.library.progress", library.name()));
      String failure = HaxelibInstaller.install(project, library.name(), library.version(), library.resolvedVersion());
      if (failure != null) {
        failed.add(library.name());
        String title = HaxeBundle.message("haxe.toolwindow.install.library.failed", library.name());
        HaxeCommandNotifications.notify(project, title, failure, NotificationType.ERROR);
      }
    }

    int installed = missing.size() - failed.size();
    String failedSummary = failed.isEmpty() ? null : HaxeBundle.message("haxe.toolwindow.install.all.missing.failed", String.join(", ", failed));
    if (installed == 0) return failedSummary;
    String summary = HaxeBundle.message("haxe.toolwindow.install.all.missing.success", installed);
    HaxeCommandNotifications.notify(project, summary, NotificationType.INFORMATION);
    if (failedSummary != null) HaxeCommandNotifications.notify(project, failedSummary, NotificationType.ERROR);
    return null;
  }
}
