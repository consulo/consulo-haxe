package com.intellij.plugins.haxe.model;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.search.FilenameIndex;
import consulo.language.psi.scope.GlobalSearchScope;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Memoizes FilenameIndex candidate lookups per file name, valid until the
 * next code change (cleared with the evaluator caches). Package-file
 * resolution probes the same names constantly - std primitives like Void or
 * Int probe "Void.hx" on every type creation and can never hit (they live in
 * StdTypes.hx) - so without the memo every probe pays a full index query.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeFilenameCandidateCache {

  private final Project project;
  private final Map<String, Collection<VirtualFile>> byName = new ConcurrentHashMap<>();

  @Inject
  public HaxeFilenameCandidateCache(Project project) {
    this.project = project;
  }

  public static HaxeFilenameCandidateCache getInstance(Project project) {
    return project.getService(HaxeFilenameCandidateCache.class);
  }

  /** All files with this name in project+library scope; empty means a definitive miss. */
  public Collection<VirtualFile> candidatesFor(String fileName) {
    return byName.computeIfAbsent(fileName, name ->
      FilenameIndex.getVirtualFilesByName(project, name, GlobalSearchScope.allScope(project)));
  }

  public void clearCaches() {
    byName.clear();
  }
}
