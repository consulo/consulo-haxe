package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.project.Project;
import com.intellij.openapi.roots.AdditionalLibraryRootsProvider;
import com.intellij.openapi.roots.SyntheticLibrary;
import consulo.virtualFileSystem.VirtualFile;

import java.util.Collection;
import java.util.List;
import consulo.annotation.component.ExtensionImpl;

/**
 * Indexes the external classpaths no module holds
 * ({@link HaxeExternalClasspathStore}): one synthetic library per folder,
 * listed under External Libraries, with nothing written to the module setup.
 */
@ExtensionImpl
public final class HaxeExternalClasspathLibraryProvider extends AdditionalLibraryRootsProvider {

  @Override
  public Collection<SyntheticLibrary> getAdditionalProjectLibraries(Project project) {
    return outsideModuleDirectories(project).stream()
      .<SyntheticLibrary>map(HaxeExternalClasspathLibrary::new)
      .toList();
  }

  @Override
  public Collection<VirtualFile> getRootsToWatch(Project project) {
    return outsideModuleDirectories(project);
  }

  private static List<VirtualFile> outsideModuleDirectories(Project project) {
    if (project.isDefault()) return List.of();
    return HaxeExternalClasspathStore.getInstance(project).outsideModuleDirectories();
  }
}
