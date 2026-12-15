package com.intellij.plugins.haxe.v2.buildtools.libraries;

import consulo.project.Project;

import java.util.Map;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * The library defines the compiler receives per {@code -lib}: {@code haxelib
 * path} prints {@code -D name=version} for the library and each transitive
 * dependency, and the compiler defines all of them. The library sync records
 * that output per container and dependency; the define context overlays, for
 * each build file, the entries of that build file's libraries. In-memory only: a fresh
 * session has no library defines until the first sync lands.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeLibraryDefinesStore {

  /** container id -> dependency name -> (define name -> value: the version, or {@code 1} when haxelib printed none). */
  private volatile Map<String, Map<String, Map<String, String>>> byContainer = Map.of();

  public static HaxeLibraryDefinesStore getInstance(Project project) {
    return project.getService(HaxeLibraryDefinesStore.class);
  }

  /**
   * The container's recorded defines per dependency name (each entry: the
   * dependency itself plus its transitives); empty until synced. Only the
   * container level is copied: the returned maps are the sync's own and must
   * stay unmodified, since define contexts hold them as part of a cache key.
   */
  public Map<String, Map<String, String>> definesByDependency(String containerId) {
    return byContainer.getOrDefault(containerId, Map.of());
  }

  /** Replaces every container's recorded defines with a sync's result; the sync's end is announced by the sync, not here. */
  public void replaceAll(Map<String, Map<String, Map<String, String>>> resolvedByContainer) {
    if (byContainer.equals(resolvedByContainer)) return;
    byContainer = Map.copyOf(resolvedByContainer);
  }
}
