package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Manual corrections to build file auto-detection, per container: files the user
 * added by hand (subfolders, unusually named project xml) and auto-detected files
 * the user hid. Shares {@code .idea/haxeBuildConfig.xml} with the other build-config
 * stores. The known build files decide the active one's single-file fallback, so
 * every change publishes {@link HaxeBuildSettingsListener}.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeBuildFiles", storages = @Storage("haxeBuildConfig.xml"))
public final class HaxeBuildFilesStore implements PersistentStateComponent<HaxeBuildFilesStore.State> {

  public static final class State {
    public List<ContainerFiles> containers = new ArrayList<>();
  }

  public static final class ContainerFiles {
    public String containerId;
    public List<String> addedPaths = new ArrayList<>();
    public List<String> hiddenPaths = new ArrayList<>();
  }

  private final @Nullable Project project;
  private State state = new State();

  @Inject
  public HaxeBuildFilesStore(Project project) {
    this.project = project;
  }

  /** State tests exercise load/get/set without a project; no events fire then. */
  public HaxeBuildFilesStore() {
    this.project = null;
  }

  public static HaxeBuildFilesStore getInstance(Project project) {
    return project.getService(HaxeBuildFilesStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.containers == null) {
      state.containers = new ArrayList<>();
    }
    state.containers.forEach(container -> {
      if (container.addedPaths == null) container.addedPaths = new ArrayList<>();
      if (container.hiddenPaths == null) container.hiddenPaths = new ArrayList<>();
    });
    this.state = state;
    HaxeBuildSettingsListener.Events.publisher(project).stateLoaded();
  }

  /** Added and hidden build files keep their entries when they, or a folder above them, are moved or renamed; whether anything changed. */
  public boolean moveFile(String oldPath, String newPath) {
    boolean changed = false;
    for (ContainerFiles container : state.containers) {
      changed |= HaxeStoredPaths.moveAll(container.addedPaths, oldPath, newPath);
      changed |= HaxeStoredPaths.moveAll(container.hiddenPaths, oldPath, newPath);
    }
    return changed;
  }

  public List<String> getAddedPaths(String containerId) {
    ContainerFiles container = find(containerId);
    return container == null ? List.of() : List.copyOf(container.addedPaths);
  }

  public List<String> getHiddenPaths(String containerId) {
    ContainerFiles container = find(containerId);
    return container == null ? List.of() : List.copyOf(container.hiddenPaths);
  }

  /** Every manually added path across all containers (for the build file watcher). */
  public List<String> getAllAddedPaths() {
    return state.containers.stream()
      .flatMap(container -> container.addedPaths.stream())
      .toList();
  }

  /** Adds a file manually; adding a previously hidden file un-hides it. */
  public void addFile(String containerId, String path) {
    ContainerFiles container = getOrCreate(containerId);
    container.hiddenPaths.remove(path);
    if (!container.addedPaths.contains(path)) {
      container.addedPaths.add(path);
    }
    HaxeBuildSettingsListener.Events.publisher(project).buildFilesChanged();
  }

  /** Removes a manual entry, or hides an auto-detected file. */
  public void removeFile(String containerId, String path) {
    ContainerFiles container = getOrCreate(containerId);
    if (!container.addedPaths.remove(path) && !container.hiddenPaths.contains(path)) {
      container.hiddenPaths.add(path);
    }
    HaxeBuildSettingsListener.Events.publisher(project).buildFilesChanged();
  }

  @Nullable
  private ContainerFiles find(String containerId) {
    return state.containers.stream()
      .filter(container -> containerId.equals(container.containerId))
      .findFirst()
      .orElse(null);
  }

  private ContainerFiles getOrCreate(String containerId) {
    ContainerFiles container = find(containerId);
    if (container == null) {
      container = new ContainerFiles();
      container.containerId = containerId;
      state.containers.add(container);
    }
    return container;
  }
}
