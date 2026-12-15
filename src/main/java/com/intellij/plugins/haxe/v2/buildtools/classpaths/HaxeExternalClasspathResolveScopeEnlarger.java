package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.virtualFileSystem.fileType.FileTypeRegistry;
import consulo.module.Module;
import consulo.project.Project;
import consulo.module.content.ProjectFileIndex;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.language.psi.ResolveScopeEnlarger;
import consulo.language.psi.scope.GlobalSearchScopesCore;
import consulo.content.scope.SearchScope;
import org.jspecify.annotations.Nullable;

import java.util.List;
import consulo.annotation.component.ExtensionImpl;

/** Widens a Haxe file's resolve scope by its module's external classpaths ({@link HaxeExternalClasspathStore}). */
// TODO: the union over every build of the module; a per-context scope would limit a file to its own build's classpaths
@ExtensionImpl
public final class HaxeExternalClasspathResolveScopeEnlarger extends ResolveScopeEnlarger {

  @Override
  public @Nullable SearchScope getAdditionalResolveScope(VirtualFile file, Project project) {
    if (!FileTypeRegistry.getInstance().isFileOfType(file, HaxeFileType.INSTANCE)) return null;
    Module module = ProjectFileIndex.getInstance(project).getModuleForFile(file);
    if (module == null) return null;

    List<VirtualFile> directories = HaxeExternalClasspathStore.getInstance(project).directoriesOf(module.getName());
    if (directories.isEmpty()) return null;
    return GlobalSearchScopesCore.directoriesScope(project, true, directories.toArray(VirtualFile.EMPTY_ARRAY));
  }
}
