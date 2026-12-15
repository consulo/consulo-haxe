package com.intellij.plugins.haxe.v2.toolwindow.actions;

import com.intellij.plugins.haxe.util.HaxeReadActions;
import consulo.application.AllIcons;
import consulo.ui.ex.action.AnActionEvent;
import consulo.application.ReadAction;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.ui.UIAccess;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.module.content.ModuleRootManager;
import consulo.ui.ex.awt.Messages;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.projectmodel.HaxeModuleWorkspace;
import org.jspecify.annotations.Nullable;
import consulo.fileChooser.FileChooser;

/**
 * Toolbar action: turn a project subfolder holding a haxe project into a real
 * module, so it shows up as a container in the tree (nested content roots are
 * fine - the platform assigns files to the innermost one).
 */
public final class HaxeAddModuleAction extends DumbAwareAction {

  public HaxeAddModuleAction() {
    super(HaxeBundle.message("haxe.toolwindow.add.module"),
          HaxeBundle.message("haxe.toolwindow.add.module.description"),
          AllIcons.General.Add);
  }

  @RequiredUIAccess
  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    if (project == null) return;

    FileChooserDescriptor descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
      .withTitle(HaxeBundle.messageValue("haxe.toolwindow.add.module.chooser"));
    // Consulo: the chooser is asynchronous
    UIAccess uiAccess = UIAccess.current();
    FileChooser.chooseFile(descriptor, project, project.getBaseDir()).whenCompleteAsync((directory, error) -> {
      if (directory != null) addModule(project, directory);
    }, uiAccess);
  }

  @RequiredUIAccess
  private static void addModule(Project project, VirtualFile directory) {
    if (ModuleManager.getInstance(project).findModuleByName(directory.getName()) != null) {
      Messages.showErrorDialog(project,
                               HaxeBundle.message("haxe.toolwindow.add.module.exists", directory.getName()),
                               HaxeBundle.message("haxe.toolwindow.add.module"));
      return;
    }
    // module-roots lookups need a read action - the EDT has no implicit read access
    Module owner = HaxeReadActions.compute(() -> contentRootOwner(project, directory));
    if (owner != null) {
      Messages.showErrorDialog(project,
                               HaxeBundle.message("haxe.toolwindow.add.module.already.root", owner.getName()),
                               HaxeBundle.message("haxe.toolwindow.add.module"));
      return;
    }
    HaxeModuleWorkspace.getInstance(project).addModuleAsync(directory);
  }

  /** The module whose CONTENT ROOT the directory already is, or null (being nested inside a root is fine). */
  @Nullable
  private static Module contentRootOwner(Project project, VirtualFile directory) {
    for (Module module : ModuleManager.getInstance(project).getModules()) {
      for (VirtualFile root : ModuleRootManager.getInstance(module).getContentRoots()) {
        if (root.equals(directory)) {
          return module;
        }
      }
    }
    return null;
  }

}
