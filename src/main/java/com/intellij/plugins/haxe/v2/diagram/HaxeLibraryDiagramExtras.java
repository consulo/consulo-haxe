package com.intellij.plugins.haxe.v2.diagram;

import consulo.application.ReadAction;
import consulo.diagram.DiagramExtras;
import consulo.diagram.DiagramNode;
import consulo.language.psi.PsiManager;
import consulo.localize.LocalizeValue;
import consulo.navigation.Navigatable;
import consulo.navigation.OpenFileDescriptorFactory;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.OpenSourceUtil;
import consulo.ui.ex.action.ActionGroup;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.haxelib.HaxelibRepositoryLayout;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryGraph;
import org.jspecify.annotations.Nullable;

/**
 * Gives the diagram's nodes a Jump to Source entry opening the file behind
 * the node: a build or include file opens itself, a library its haxelib.json
 * - where its requirement arrows come from - or, without one, its folder in
 * the Project view.
 */
// Consulo: the platform's diagram editor has no data-sink hook for the selection's
// navigatables; the node's context menu carries the source action instead
final class HaxeLibraryDiagramExtras extends DiagramExtras<HaxeLibraryDiagramElement> {

  @Override
  public @Nullable ActionGroup getNodeActionGroup(DiagramNode<HaxeLibraryDiagramElement> node) {
    HaxeLibraryDiagramElement element = node.getIdentifyingElement();
    DefaultActionGroup group = new DefaultActionGroup();
    group.add(new DumbAwareAction(LocalizeValue.localizeTODO("Jump to Source"), LocalizeValue.empty(), PlatformIconGroup.actionsEditsource()) {
      @Override
      @RequiredUIAccess
      public void actionPerformed(AnActionEvent e) {
        Project project = e.getData(Project.KEY);
        if (project == null) return;
        Navigatable navigatable = ReadAction.compute(() -> {
          VirtualFile file = sourceFileOf(element, HaxeLibraryGraph.getInstance(project));
          return file == null ? null : navigatableOf(project, file);
        });
        if (navigatable != null) OpenSourceUtil.navigate(project, true, navigatable);
      }
    });
    return group;
  }

  /** The file a node stands for: the build or include file itself, a library's manifest, else the library's folder; null when nothing is on disk. */
  @Nullable
  static VirtualFile sourceFileOf(HaxeLibraryDiagramElement element, HaxeLibraryGraph graph) {
    if (element.isBuildFile()) return LocalFileSystem.getInstance().findFileByPath(element.key());
    VirtualFile root = HaxeLibraryDiagramSources.libraryRoot(graph, element.key());
    if (root == null) return null;
    VirtualFile manifest = root.findChild(HaxelibRepositoryLayout.MANIFEST_FILE_NAME);
    return manifest != null ? manifest : root;
  }

  /** A file opens in the editor; a folder is selected in the Project view. */
  @Nullable
  private static Navigatable navigatableOf(Project project, VirtualFile file) {
    if (file.isDirectory()) return PsiManager.getInstance(project).findDirectory(file);
    return OpenFileDescriptorFactory.getInstance(project).newBuilder(file).build();
  }
}
