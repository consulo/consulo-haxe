package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.application.ApplicationManager;
import consulo.ui.ModalityState;
import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.project.Project;
import consulo.module.ModuleManager;
import consulo.module.content.ProjectFileIndex;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.classpaths.HaxeExternalClasspaths.ExternalClasspath;
import consulo.language.psi.PsiManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Every module's external classpaths ({@link HaxeExternalClasspaths}) as the
 * last library sync found them, read by the resolve and use scope enlargers,
 * the synthetic libraries and the Haxe roots. In-memory only: every project
 * open runs a library sync, which publishes them before its haxelib lookups.
 * A change makes the platform re-read the project roots, then drops the
 * resolve scopes and rehighlights.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeExternalClasspathStore {

  private final Project project;
  private volatile Map<String, List<ExternalClasspath>> byModuleName = Map.of();

  @Inject
  public HaxeExternalClasspathStore(Project project) {
    this.project = project;
  }

  public static HaxeExternalClasspathStore getInstance(Project project) {
    return project.getService(HaxeExternalClasspathStore.class);
  }

  /** Replaces every module's external classpaths; a change refreshes the roots, the scopes and the highlighting. */
  public void replaceAll(Map<String, List<ExternalClasspath>> classpathsByModuleName) {
    if (classpathsByModuleName.equals(byModuleName)) return;
    byModuleName = Map.copyOf(classpathsByModuleName);
    refreshLater();
  }

  /** The module's external classpath folders. */
  public List<VirtualFile> directoriesOf(String moduleName) {
    return validDirectories(byModuleName.getOrDefault(moduleName, List.of()).stream());
  }

  /** Every module's external classpath folders, each once. */
  public List<VirtualFile> allDirectories() {
    return validDirectories(allClasspaths());
  }

  /** The external classpath folders no module's content holds. */
  public List<VirtualFile> outsideModuleDirectories() {
    return validDirectories(allClasspaths().filter(ExternalClasspath::outsideModules));
  }

  /** The modules whose external classpaths hold the file. */
  public List<String> modulesReaching(VirtualFile file) {
    List<String> moduleNames = new ArrayList<>();
    for (Map.Entry<String, List<ExternalClasspath>> entry : byModuleName.entrySet()) {
      boolean reaches = entry.getValue().stream().anyMatch(classpath -> VirtualFileUtil.isAncestor(classpath.directory(), file, false));
      if (reaches) {
        moduleNames.add(entry.getKey());
      }
    }
    return moduleNames;
  }

  private Stream<ExternalClasspath> allClasspaths() {
    return byModuleName.values()
      .stream()
      .flatMap(List::stream);
  }

  private static List<VirtualFile> validDirectories(Stream<ExternalClasspath> classpaths) {
    return classpaths
      .map(ExternalClasspath::directory)
      .filter(VirtualFile::isValid)
      .distinct()
      .toList();
  }

  private void refreshLater() {
    ApplicationManager.getApplication().invokeLater(this::refresh, ModalityState.nonModal(), project.getDisposed());
  }

  /**
   * The roots change makes the platform re-read the synthetic libraries and
   * index new ones, and clears the Haxe roots and resolver caches; the PSI
   * cache drop clears the resolve scopes, which follow PSI changes only.
   */
  private void refresh() {
    // no model edit: the event alone makes the platform re-read the providers
    Runnable noModelEdit = () -> {};
    // Consulo: ProjectRootManagerEx is internal; a commit of the unchanged module model fires the roots change
    WriteAction.run(() -> {
      if (project.isDisposed()) return;
      noModelEdit.run();
      ModuleManager.getInstance(project).getModifiableModel().commit();
    });
    readSyntheticLibraries();
    WriteAction.run(() -> PsiManager.getInstance(project).dropPsiCaches());
    DaemonCodeAnalyzer.getInstance(project).restart("haxe: external classpaths changed");
  }

  /**
   * The file index reads the synthetic libraries again on its next file
   * query, but its package lookups do not wait for that: one asked first
   * caches the old package roots until the next roots change. A file query
   * right after the change makes the package of an outside folder resolve.
   */
  private void readSyntheticLibraries() {
    List<VirtualFile> outsideDirectories = outsideModuleDirectories();
    if (outsideDirectories.isEmpty()) return;
    ProjectFileIndex fileIndex = ProjectFileIndex.getInstance(project);
    ReadAction.compute(() -> fileIndex.isInLibrary(outsideDirectories.getFirst()));
  }
}
