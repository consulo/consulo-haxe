package com.intellij.plugins.haxe.v2.testing;

import com.intellij.ide.highlighter.XmlFileType;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLFileType;
import com.intellij.plugins.haxe.v2.buildsystem.*;
import com.intellij.plugins.haxe.v2.buildtools.*;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeTestsBuildFileStore;
import consulo.language.psi.PsiFile;
import consulo.language.psi.search.FileTypeIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.CachedValueProvider;
import consulo.application.util.CachedValuesManager;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The tests build owning a source path, with the framework that build
 * declares — what every test entry point (gutter markers, context-menu runs)
 * needs before it can compile a selection: the build supplies classpaths,
 * defines and libraries, the framework the template and detection.
 * Ownership is by PATH: among the marked-or-conventional tests builds whose
 * classpaths contain the file or directory (see {@link #candidateTestsPaths}),
 * the one with the most specific classpath wins, ties going to the earlier
 * candidate. An hxml build's work directory counts as a classpath (haxe's
 * implicit one), so a root-level tests build would otherwise claim every file
 * of a nested one. Nothing claims a path outside every build. Resolved from a
 * project-level cache of the builds' classpaths, dropped by the shared build
 * inputs ({@link HaxeBuildInputs}: marks, sections, work directories, syncs,
 * build-file content) and the VFS structure (see {@link #dependencies}) —
 * never by the whole-PSI counter, which bumps on every keystroke.
 */
public record HaxeTestContext(HaxeTestFramework framework, String testsBuildPath) {

  /** One tests build and the source directories it compiles. */
  private record Ownership(HaxeTestContext context, List<String> sourceDirectories) {
  }

  /** The file's context, or null when no marked-or-conventional tests build owns it (or its framework has no single-run support). */
  @Nullable
  public static HaxeTestContext forFile(PsiFile file) {
    VirtualFile virtualFile = file.getVirtualFile();
    return virtualFile == null ? null : owning(file.getProject(), virtualFile);
  }

  /** The file's or directory's context: the build whose classpath contains it, or whose classpath root it is. */
  @Nullable
  public static HaxeTestContext owning(Project project, VirtualFile fileOrDirectory) {
    return forPath(project, fileOrDirectory.getPath());
  }

  @Nullable
  private static HaxeTestContext forPath(Project project, String path) {
    // TODO: a directory ABOVE a classpath root (the tests build's own directory) is claimed by nothing
    List<Ownership> closest = HaxeBuildOwnership.closest(path, ownerships(project), Ownership::sourceDirectories);
    return closest.isEmpty() ? null : closest.getFirst().context();
  }

  private static List<Ownership> ownerships(Project project) {
    return CachedValuesManager.getManager(project).getCachedValue(project, () ->
      CachedValueProvider.Result.create(computeOwnerships(project), dependencies(project)));
  }

  private static Object [] dependencies(Project project) {
    // the candidate discovery enumerates the project's files, so the VFS structure counts too
    return ArrayUtil.append(HaxeBuildInputs.getInstance(project).dependencies(), VirtualFileManager.VFS_STRUCTURE_MODIFICATIONS);
  }

  private static List<Ownership> computeOwnerships(Project project) {
    List<Ownership> ownerships = new ArrayList<>();
    for (String testsPath : candidateTestsPaths(project)) {
      HaxeBuildFile testsBuild = HaxeBuildFileScanner.findBuildFile(project, testsPath);
      if (testsBuild == null) continue;
      // lime-family ownership/detection reads the project xml's DECLARED
      // sources and haxelibs (no tool run) - precise enough to claim a file
      // TODO: single runs for nmml tests builds (see the TODO in HaxeTestLaunchPlanner.plan)
      boolean supported = testsBuild.type() == HaxeBuildFileType.HXML || LimeProjects.isLimeFamily(testsBuild.type());
      if (!supported) continue;
      // ONE inspection per candidate: its classpaths decide ownership, its
      // -lib declarations the framework
      HaxeBuildFileInfo info = HaxeBuildSections.inspectSelected(project, testsBuild);
      // a build declaring no framework lib offers no runs - the detection
      // default must not turn an application build into a utest run
      HaxeTestFramework framework = HaxeTestFrameworks.detectedFramework(info.libraries());
      if (framework == null || framework.singleRunTemplate(false) == null) continue;
      List<String> sourceDirectories = HaxeBuildClasspaths.sourceDirectories(project, testsBuild, info.classpaths());
      ownerships.add(new Ownership(new HaxeTestContext(framework, testsPath), List.copyOf(sourceDirectories)));
    }
    return List.copyOf(ownerships);
  }

  /**
   * The tests builds a path can belong to: the explicitly MARKED ones first,
   * then the CONVENTIONAL candidates among the project's hxml and
   * lime-family project files (test.hxml/tests.hxml names, files under a
   * tests/ directory) minus the explicitly EXCLUDED ones — the same per-file
   * toggle rule the tool window's Tests rows follow, so a project that never
   * explicitly marked anything still gets runs. The discovery enumerates
   * every hxml and xml file in project scope, hence the project-level cache.
   */
  private static List<String> candidateTestsPaths(Project project) {
    HaxeTestsBuildFileStore store = HaxeTestsBuildFileStore.getInstance(project);
    List<String> candidates = new ArrayList<>(store.getAllTestsFilePaths());
    List<String> excluded = store.getAllExcludedFilePaths();
    for (VirtualFile hxml : FileTypeIndex.getFiles(HXMLFileType.INSTANCE, GlobalSearchScope.projectScope(project))) {
      addConventional(project, candidates, excluded, hxml);
    }
    for (VirtualFile xml : FileTypeIndex.getFiles(XmlFileType.INSTANCE, GlobalSearchScope.projectScope(project))) {
      // the cheap path check gates the per-file type detection
      if (isConventionalTestsPath(project, xml) && LimeProjects.isLimeFamily(HaxeBuildFileScanner.detectType(project, xml))) {
        addConventional(project, candidates, excluded, xml);
      }
    }
    return List.copyOf(candidates);
  }

  private static void addConventional(Project project,
                                      List<String> candidates,
                                      List<String> excluded,
                                      VirtualFile file) {
    String path = file.getPath();
    boolean conventional = isConventionalTestsPath(project, file) && !excluded.contains(path);
    if (conventional && !candidates.contains(path)) {
      candidates.add(path);
    }
  }

  /** The store's convention, relative to the file's container root - the same answer the tool window's Tests rows give. */
  private static boolean isConventionalTestsPath(Project project, VirtualFile file) {
    String containerRoot = HaxeContainers.containerRootPath(project, HaxeContainers.containerIdFor(project, file));
    return HaxeTestsBuildFileStore.isConventionalTestsPath(file.getPath(), containerRoot);
  }
}
