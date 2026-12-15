package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.ide.localize.IdeLocalize;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ui.view.tree.AbstractTreeNode;
import consulo.project.ui.view.tree.PsiDirectoryNode;
import consulo.project.ui.view.tree.TreeStructureProvider;
import consulo.project.ui.view.tree.ViewSettings;
import consulo.ui.ex.tree.PresentationData;
import consulo.ui.ex.tree.TreeNode;
import consulo.ui.image.Image;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Lists the external classpath folders no module holds
 * ({@link HaxeExternalClasspathLibraryProvider}) under External Libraries,
 * one node per folder.
 * <p>
 * Consulo: upstream's synthetic libraries are listed by the platform's External Libraries node; Consulo's node
 * lists order entries only, so the folders are appended to its children here.
 */
@ExtensionImpl
public final class HaxeExternalClasspathTreeStructureProvider implements TreeStructureProvider {

  private final Project project;

  @Inject
  public HaxeExternalClasspathTreeStructureProvider(Project project) {
    this.project = project;
  }

  @Override
  @RequiredReadAction
  @SuppressWarnings("rawtypes")
  public Collection<AbstractTreeNode> modify(AbstractTreeNode parent, Collection<AbstractTreeNode> children, ViewSettings settings) {
    if (!settings.isShowLibraryContents() || !isExternalLibrariesNode(parent)) return children;
    Collection<HaxeExternalClasspathLibrary> libraries = HaxeExternalClasspathLibraryProvider.librariesOf(project);
    if (libraries.isEmpty()) return children;

    List<AbstractTreeNode> result = new ArrayList<>(children);
    PsiManager psiManager = PsiManager.getInstance(project);
    for (HaxeExternalClasspathLibrary library : libraries) {
      PsiDirectory directory = psiManager.findDirectory(library.getDirectory());
      if (directory != null) {
        result.add(new LibraryNode(project, directory, settings, library));
      }
    }
    return result;
  }

  /**
   * The project root's External Libraries node. Consulo: its class is not API, so it is recognized as the
   * project node's child carrying the External Libraries label.
   */
  @SuppressWarnings("rawtypes")
  private static boolean isExternalLibrariesNode(AbstractTreeNode<?> node) {
    if (!(node.getValue() instanceof String label)) return false;
    TreeNode parent = node.getParent();
    return parent != null
           && parent.getValue() instanceof Project
           && label.equals(IdeLocalize.nodeProjectviewExternalLibraries().get());
  }

  private static final class LibraryNode extends PsiDirectoryNode {
    private final HaxeExternalClasspathLibrary library;

    LibraryNode(Project project, PsiDirectory directory, ViewSettings settings, HaxeExternalClasspathLibrary library) {
      super(project, directory, settings);
      this.library = library;
    }

    @Override
    @RequiredReadAction
    protected void updateImpl(PresentationData data) {
      super.updateImpl(data);
      data.setPresentableText(library.getPresentableText());
      // the presentable text already names the folder
      data.setLocationString(LocalizeValue.empty());
      Image icon = library.getIcon();
      if (icon != null) data.setIcon(icon);
    }
  }
}
