package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.AnActionEvent;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.ui.UIAccess;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.awt.Messages;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeKnownBuildFiles;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.BuildFileRow;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.BuildGroupNode;
import org.jspecify.annotations.Nullable;
import consulo.fileChooser.FileChooser;

/**
 * Tree context menu on the Build group (or a build file row): registers a build
 * file by hand - subfolders and project xml files with non-standard names are not
 * auto-detected.
 */
public final class HaxeAddBuildFileAction extends DumbAwareAction implements AnActionWithSyncUpdate {

  private final HaxeToolWindowPanel panel;

  public HaxeAddBuildFileAction(HaxeToolWindowPanel panel) {
    super(HaxeBundle.message("haxe.toolwindow.add.build.file"));
    this.panel = panel;
  }

  @RequiredUIAccess
  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    String containerId = selectedContainerId();
    if (project == null || containerId == null) return;

    FileChooserDescriptor descriptor = FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor()
      .withTitle(HaxeBundle.messageValue("haxe.toolwindow.add.build.file.chooser.title"))
      .withFileFilter(file -> HaxeBuildFileScanner.hasBuildFileExtension(file.getPath()));

    // Consulo: the chooser is asynchronous
    UIAccess uiAccess = UIAccess.current();
    FileChooser.chooseFile(descriptor, project, project.getBaseDir()).whenCompleteAsync((chosen, error) -> {
      if (chosen != null) register(project, containerId, chosen);
    }, uiAccess);
  }

  @RequiredUIAccess
  private static void register(Project project, String containerId, VirtualFile chosen) {
    if (HaxeBuildFileScanner.detectType(project, chosen) == null) {
      Messages.showErrorDialog(project,
                               HaxeBundle.message("haxe.toolwindow.add.build.file.invalid", chosen.getName()),
                               HaxeBundle.message("haxe.toolwindow.add.build.file.chooser.title"));
      return;
    }

    HaxeKnownBuildFiles.registerBuildFile(project, containerId, chosen, null);
  }

  @Override
  public void update(AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(selectedContainerId() != null);
  }

  @Nullable
  private String selectedContainerId() {
    return switch (panel.getSelectedUserObject()) {
      case BuildGroupNode buildGroup -> buildGroup.containerId();
      case BuildFileRow row -> row.containerId();
      case null, default -> null;
    };
  }

}
