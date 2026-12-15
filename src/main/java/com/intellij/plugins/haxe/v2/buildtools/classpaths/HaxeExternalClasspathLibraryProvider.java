package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.language.psi.stub.IndexableSetContributor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import consulo.annotation.component.ExtensionImpl;

/**
 * Indexes the external classpaths no module holds
 * ({@link HaxeExternalClasspathStore}): one synthetic library per folder,
 * with nothing written to the module setup.
 * <p>
 * Consulo: upstream is an IntelliJ {@code AdditionalLibraryRootsProvider}. Consulo indexes extra roots through
 * {@link IndexableSetContributor} (as consulo-perl5's PerlLibraryProvider does), the folders are listed under
 * External Libraries by {@link HaxeExternalClasspathTreeStructureProvider}, and resolution reaches them through
 * the resolve/use scope enlargers. The roots change the store fires re-reads them, so upstream's
 * getRootsToWatch has no counterpart.
 * TODO Consulo platform: no project-level additional library roots in the root index (IntelliJ's
 *  AdditionalLibraryRootsProvider / SyntheticLibrary), so ProjectFileIndex#isInLibrary and the libraries scope
 *  do not cover these folders.
 */
@ExtensionImpl
public final class HaxeExternalClasspathLibraryProvider extends IndexableSetContributor {

  public Collection<HaxeExternalClasspathLibrary> getAdditionalProjectLibraries(Project project) {
    return librariesOf(project);
  }

  static List<HaxeExternalClasspathLibrary> librariesOf(Project project) {
    return outsideModuleDirectories(project).stream()
      .map(HaxeExternalClasspathLibrary::new)
      .toList();
  }

  @Override
  public Set<VirtualFile> getAdditionalProjectRootsToIndex(Project project) {
    if (project.isDisposed()) return Set.of();
    Set<VirtualFile> roots = new LinkedHashSet<>();
    for (HaxeExternalClasspathLibrary library : getAdditionalProjectLibraries(project)) {
      for (VirtualFile root : library.getSourceRoots()) {
        if (root.isValid()) roots.add(root);
      }
    }
    return roots;
  }

  @Override
  public Set<VirtualFile> getAdditionalRootsToIndex() {
    return Set.of();
  }

  private static List<VirtualFile> outsideModuleDirectories(Project project) {
    if (project.isDefault()) return List.of();
    return HaxeExternalClasspathStore.getInstance(project).outsideModuleDirectories();
  }
}
