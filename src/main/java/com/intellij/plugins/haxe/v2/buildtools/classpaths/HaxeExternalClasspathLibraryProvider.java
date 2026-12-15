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
 * TODO Consulo: upstream is an IntelliJ {@code AdditionalLibraryRootsProvider} (missing in Consulo). The closest
 *  API is {@link IndexableSetContributor}: the folders are indexed, but not listed under External Libraries and
 *  not part of the libraries scope; {@link #getRootsToWatch(Project)} is not used by the platform.
 */
@ExtensionImpl
public final class HaxeExternalClasspathLibraryProvider extends IndexableSetContributor {

  public Collection<HaxeExternalClasspathLibrary> getAdditionalProjectLibraries(Project project) {
    return outsideModuleDirectories(project).stream()
      .map(HaxeExternalClasspathLibrary::new)
      .toList();
  }

  public Collection<VirtualFile> getRootsToWatch(Project project) {
    return outsideModuleDirectories(project);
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
