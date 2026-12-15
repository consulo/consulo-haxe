package com.intellij.plugins.haxe.v2.toolwindow;

import consulo.project.ui.view.ProjectView;
import consulo.document.Document;
import consulo.document.FileDocumentManager;
import consulo.navigation.OpenFileDescriptor;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.project.Project;
import consulo.module.content.layer.orderEntry.LibraryOrderEntry;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.orderEntry.OrderEntry;
import consulo.content.OrderRootType;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.ui.ex.toolWindow.ToolWindow;
import consulo.project.ui.wm.ToolWindowId;
import consulo.project.ui.wm.ToolWindowManager;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileNavigation;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibrarySync;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.*;
import consulo.navigation.Navigatable;
import org.jspecify.annotations.Nullable;

import java.io.IOException;

/**
 * Jump-to-source targets for tool window rows: build file and action rows open the
 * build file, define rows land on the define's declaration (best effort), library
 * rows select the library under External Libraries in the Project view.
 */
public final class HaxeToolWindowNavigation {

  private HaxeToolWindowNavigation() {
  }

  @Nullable
  public static Navigatable forSelection(Project project, @Nullable Object userObject) {
    return switch (userObject) {
      case BuildFileRow row -> fileDescriptor(project, row.buildFile().file());
      case TargetNode targetNode -> fileDescriptor(project, targetNode.buildFile().file());
      case ActionsGroupNode actionsGroup -> pathDescriptor(project, actionsGroup.ownerId());
      case ActionNode actionNode -> pathDescriptor(project, actionNode.ownerId());
      case ProgramNode programNode -> fileDescriptor(project, programNode.buildFile().file());
      case DefineNode defineNode -> new DefineNavigatable(project, defineNode);
      case LibraryNode libraryNode -> new LibraryNavigatable(project, libraryNode.name());
      case null, default -> null;
    };
  }

  @Nullable
  private static Navigatable fileDescriptor(Project project, VirtualFile file) {
    return file.isValid() ? new OpenFileDescriptor(project, file) : null;
  }

  @Nullable
  private static Navigatable pathDescriptor(Project project, String path) {
    VirtualFile file = LocalFileSystem.getInstance().findFileByPath(path);
    return file == null ? null : fileDescriptor(project, file);
  }

  /** Locates the define's declaration lazily, at navigation time. */
  private record DefineNavigatable(Project project, DefineNode define) implements Navigatable {

    @Override
    public void navigate(boolean requestFocus) {
      VirtualFile file = define.owner().file();
      if (!file.isValid()) return;
      int offset = HaxeBuildFileNavigation.findDefineOffset(loadText(file), define.owner().type(), define.name());
      new OpenFileDescriptor(project, file, offset).navigate(requestFocus);
    }

    private static String loadText(VirtualFile file) {
      Document document = FileDocumentManager.getInstance().getCachedDocument(file);
      if (document != null) {
        return document.getText();
      }
      try {
        return VfsUtilCore.loadText(file);
      }
      catch (IOException e) {
        return "";
      }
    }

    @Override
    public boolean canNavigate() {
      return define.owner().file().isValid();
    }

    @Override
    public boolean canNavigateToSource() {
      return canNavigate();
    }
  }

  /** Selects the synced haxelib module library's root under External Libraries. */
  private record LibraryNavigatable(Project project, String libraryName) implements Navigatable {

    @Override
    public void navigate(boolean requestFocus) {
      VirtualFile root = findLibraryRoot();
      if (root == null) return;
      ToolWindow projectView = ToolWindowManager.getInstance(project).getToolWindow(ToolWindowId.PROJECT_VIEW);
      if (projectView != null) {
        projectView.activate(() -> ProjectView.getInstance(project).select(null, root, requestFocus));
      }
    }

    /** Order-entry walks need a read action - navigate/canNavigate arrive on raw EDT clicks. */
    @Nullable
    private VirtualFile findLibraryRoot() {
      return HaxeReadActions.compute(this::findLibraryRootUnderLock);
    }

    @Nullable
    private VirtualFile findLibraryRootUnderLock() {
      for (Module module : ModuleManager.getInstance(project).getModules()) {
        for (OrderEntry orderEntry : ModuleRootManager.getInstance(module).getOrderEntries()) {
          if (orderEntry instanceof LibraryOrderEntry libraryEntry
              && HaxeLibrarySync.isManagedEntryFor(libraryEntry.getLibraryName(), libraryName)) {
            VirtualFile[] roots = libraryEntry.getRootFiles(OrderRootType.CLASSES);
            if (roots.length > 0) {
              return roots[0];
            }
          }
        }
      }
      return null;
    }

    @Override
    public boolean canNavigate() {
      return findLibraryRoot() != null;
    }

    @Override
    public boolean canNavigateToSource() {
      return false;
    }
  }
}
