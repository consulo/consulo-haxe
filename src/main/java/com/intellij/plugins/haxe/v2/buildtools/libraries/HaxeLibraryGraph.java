package com.intellij.plugins.haxe.v2.buildtools.libraries;

import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeDefine;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeLibDependency;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * The libraries the last sync resolved and how they depend on each other.
 * A node is one library as {@code haxelib path} printed it; its edges are
 * the dependencies the library's haxelib.json declares, each with the
 * version it requires. Per container the sync also records, for every
 * library a build file declares, the libraries that declaration brings in:
 * the closure {@code haxelib path} prints, the declared library first.
 * Resolve contexts use the closures to give a file of a transitively reached
 * library the builds that reach it; the tool window shows the edges. In
 * memory only: empty until the first sync lands.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeLibraryGraph {

  /** A dependency a haxelib.json declares: the name and the version it requires, null when any version does. */
  public record Requirement(String name, @Nullable String version) {
  }

  /**
   * One resolved library: its name as haxelib printed it, the version
   * haxelib selected (null when it printed none), what its haxelib.json
   * requires, the defines its extraParams.hxml sets, and the folder that
   * haxelib.json sits in (null when none was found).
   */
  public record Library(String name,
                        @Nullable String version,
                        List<Requirement> requires,
                        List<HaxeDefine> extraDefines,
                        @Nullable String root) {
  }

  /** By lower-cased name. */
  private volatile Map<String, Library> libraries = Map.of();
  /** Container id, then lower-cased declared library, to the names the declaration brings in. */
  private volatile Map<String, Map<String, List<String>>> closures = Map.of();
  private volatile boolean synced;

  public static HaxeLibraryGraph getInstance(Project project) {
    return project.getService(HaxeLibraryGraph.class);
  }

  /** Whether a sync has landed since the project opened; before the first one the graph is empty, not resolved. */
  public boolean hasSynced() {
    return synced;
  }

  /** The resolved library of the name, whatever its case; null when no sync resolved it. */
  @Nullable
  public Library library(String name) {
    return libraries.get(HaxeLibDependency.key(name));
  }

  /**
   * Every library a container's declared library brings in, the declared one
   * first, in {@code haxelib path} order; empty before a sync or for a
   * library the container does not declare.
   */
  public List<String> closureOf(String containerId, String declaredLibrary) {
    Map<String, List<String>> byDeclared = closures.getOrDefault(containerId, Map.of());
    return byDeclared.getOrDefault(HaxeLibDependency.key(declaredLibrary), List.of());
  }

  /** Replaces the whole picture with a sync's result; keys may come in any case. */
  public void replaceAll(Map<String, Library> byName, Map<String, Map<String, List<String>>> closuresByContainer) {
    Map<String, Library> normalizedLibraries = new HashMap<>();
    byName.forEach((name, library) -> normalizedLibraries.put(HaxeLibDependency.key(name), library));
    Map<String, Map<String, List<String>>> normalizedClosures = new HashMap<>();
    closuresByContainer.forEach((containerId, byDeclared) -> {
      Map<String, List<String>> normalized = new HashMap<>();
      byDeclared.forEach((declared, members) -> normalized.put(HaxeLibDependency.key(declared), List.copyOf(members)));
      normalizedClosures.put(containerId, Map.copyOf(normalized));
    });
    libraries = Map.copyOf(normalizedLibraries);
    closures = Map.copyOf(normalizedClosures);
    synced = true;
  }

}
