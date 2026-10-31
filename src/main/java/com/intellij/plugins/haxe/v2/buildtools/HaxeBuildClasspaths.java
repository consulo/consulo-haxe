package com.intellij.plugins.haxe.v2.buildtools;

import com.intellij.plugins.haxe.util.HaxeExternalPaths;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibrarySync;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import consulo.module.content.layer.OrderEnumerator;
import consulo.content.OrderRootType;
import consulo.util.io.FileUtil;
import consulo.util.io.OSAgnosticPathUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileType;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import consulo.content.base.SourcesOrderRootType;

/**
 * The directories a build's sources come from: its declared classpaths,
 * resolved against the file's work directory ({@link HaxeBuildWorkDirectories})
 * — hxml {@code -cp} entries of the selected section; for the lime family the
 * raw {@code <source>}/{@code <classpath>} entries of the project xml (no tool
 * run, so haxelib-provided paths are not seen). An hxml build also gets its
 * work directory itself: haxe treats the directory it runs in as an implicit
 * classpath (the file's own folder plays no part unless it IS that directory).
 * The lime tools compile from their export folder, which holds no sources, so
 * xml builds get only their declared entries. Name-based lookups scope
 * themselves to these — test-result
 * navigation and debugger source mapping would otherwise pick a same-named
 * file from a SIBLING project in the same IDE project.
 */
public final class HaxeBuildClasspaths {

  private HaxeBuildClasspaths() {
  }

  /** An hxml classpath entry trimmed and normalized to VFS (forward-slash) separators. */
  static String normalizeEntry(String entry) {
    return FileUtil.toSystemIndependentName(entry.trim());
  }

  /**
   * The entry resolved to an existing DIRECTORY - absolute entries directly,
   * relative ones against the anchor - or null, also for an entry naming no
   * usable path.
   */
  @Nullable
  static VirtualFile resolveClasspathEntry(VirtualFile anchor, String entry) {
    String normalized = normalizeEntry(entry);
    if (HaxeExternalPaths.pathOf(normalized) == null) return null;
    VirtualFile resolved = OSAgnosticPathUtil.isAbsolute(normalized)
                           ? LocalFileSystem.getInstance().findFileByPath(normalized)
                           : anchor.findFileByRelativePath(normalized);
    return resolved != null && resolved.isDirectory() ? resolved : null;
  }

  /** Absolute directory paths (VFS separators), or empty when the build file cannot be inspected. Call in a read action. */
  public static List<String> sourceDirectories(Project project, String buildFilePath) {
    HaxeBuildFile buildFile = HaxeBuildFileScanner.findBuildFile(project, buildFilePath);
    if (buildFile == null) return List.of();
    List<String> classpaths = HaxeBuildSections.inspectSelected(project, buildFile).classpaths();
    return sourceDirectories(project, buildFile, classpaths);
  }

  /** Same, for a caller that already inspected the build file (no second parse of its selected section). Call in a read action. */
  public static List<String> sourceDirectories(Project project,
                                               HaxeBuildFile buildFile,
                                               List<String> classpaths) {
    VirtualFile anchor = HaxeBuildWorkDirectories.anchor(project, buildFile.file());
    if (anchor == null) return List.of();

    List<String> directories = new ArrayList<>();
    if (buildFile.type() == HaxeBuildFileType.HXML) {
      directories.add(anchor.getPath());
    }
    for (VirtualFile directory : resolvedDirectories(anchor, classpaths)) {
      directories.add(directory.getPath());
    }

    // -lib sources live outside the -cp entries; the sync'd managed module
    // libraries carry their resolved roots - include them so a file inside
    // library code stays in scope. The module's union of libraries
    // over-includes, which errs on the safe (fail-open) side.
    Module module = ModuleUtilCore.findModuleForFile(buildFile.file(), project);
    if (module != null) {
      collectManagedLibraryRoots(module, directories);
    }
    return directories;
  }

  /**
   * The build's own classpath entries (its selected section) as existing
   * directories: without the implicit work directory and the library roots
   * {@link #sourceDirectories} adds. Call in a read action.
   */
  public static List<VirtualFile> declaredDirectories(Project project, HaxeBuildFile buildFile) {
    VirtualFile anchor = HaxeBuildWorkDirectories.anchor(project, buildFile.file());
    if (anchor == null) return List.of();
    List<String> classpaths = HaxeBuildSections.inspectSelected(project, buildFile).classpaths();
    return resolvedDirectories(anchor, classpaths);
  }

  static List<VirtualFile> resolvedDirectories(VirtualFile anchor, List<String> classpaths) {
    List<VirtualFile> directories = new ArrayList<>();
    for (String classpath : classpaths) {
      VirtualFile resolved = resolveClasspathEntry(anchor, classpath);
      if (resolved != null) {
        directories.add(resolved);
      }
    }
    return directories;
  }

  private static void collectManagedLibraryRoots(Module module, List<String> directories) {
    OrderEnumerator.orderEntries(module).forEachLibrary(library -> {
      String name = library.getName();
      if (name == null || !name.startsWith(HaxeLibrarySync.MANAGED_PREFIX)) {
        return true;
      }
      for (VirtualFile root : library.getFiles(SourcesOrderRootType.getInstance())) {
        if (root.isDirectory()) {
          directories.add(root.getPath());
        }
      }
      return true;
    });
  }
}
