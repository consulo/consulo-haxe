package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.AnActionEvent;
import consulo.language.editor.CommonDataKeys;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.ui.ex.popup.JBPopupFactory;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.buildtools.HaxeContainers;
import com.intellij.plugins.haxe.v2.buildtools.HaxeKnownBuildFiles;
import consulo.ui.ex.awt.SimpleListCellRenderer;

import java.util.List;

/**
 * Project-view context menu: registers the selected hxml/project-xml file as a
 * Haxe build file of a container — the counterpart of the tool window's Add
 * Build File, reachable from where users actually see the file. Offered for a
 * file the tool window does not show yet. The file's own container is
 * preselected; with several containers a chooser pops up. Registration
 * triggers the sync pipeline, so libraries and the tree follow immediately.
 */
@ActionImpl(id = "Haxe.RegisterBuildFile", parents = @ActionParentRef(@ActionRef(id = "ProjectViewPopupMenu")))
public final class HaxeRegisterBuildFileAction extends DumbAwareAction implements AnActionWithSyncUpdate {

  public HaxeRegisterBuildFileAction() {
    super(HaxeBundle.messageValue("haxe.register.build.file.action.text"),
          HaxeBundle.messageValue("haxe.register.build.file.action.description"));
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
    boolean applicable = project != null
      && file != null
      && !file.isDirectory()
      && HaxeBuildFileScanner.detectType(project, file) != null
      && !HaxeKnownBuildFiles.isKnown(project, file.getPath());
    e.getPresentation().setEnabledAndVisible(applicable);
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
    if (project == null || file == null) return;

    List<String> containerIds = HaxeContainers.containerIds(project);
    String owner = HaxeContainers.containerIdFor(project, file);
    String preselected = containerIds.contains(owner) ? owner : containerIds.getFirst();
    if (containerIds.size() == 1) {
      HaxeKnownBuildFiles.registerBuildFile(project, preselected, file, null);
      return;
    }
    JBPopupFactory.getInstance()
      .createPopupChooserBuilder(containerIds)
      .setTitle(HaxeBundle.message("haxe.register.build.file.module.chooser.title"))
      .setRenderer(SimpleListCellRenderer.<String>create("", id -> HaxeContainers.isProjectRoot(id) ? project.getName() : id))
      .setSelectedValue(preselected, true)
      .setItemChosenCallback(containerId -> HaxeKnownBuildFiles.registerBuildFile(project, containerId, file, null))
      .createPopup()
      .showInBestPositionFor(e.getDataContext());
  }

}
