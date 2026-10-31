package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.component.persist.StoragePathMacros;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * The resolve-context switcher's per-file choices, by source file path: the
 * build file the user pinned a file to and, for the session only, the
 * followed context - the build a navigation carried over from the file it
 * was opened from. A pin wins over the followed context and the automatic
 * choice; "Select automatically" clears both. Pins live in the workspace
 * file: a per-developer setting, not project configuration.
 */
// TODO: multiverse: the editor's selected context, onContextPicked and the reset action replace this store
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeResolveContexts", storages = @Storage(StoragePathMacros.WORKSPACE_FILE))
public final class HaxeResolveContextStore implements PersistentStateComponent<HaxeResolveContextStore.State> {

  public static final class State {
    public Map<String, String> buildFileByFile = new TreeMap<>();
  }

  private final @Nullable Project project;
  private State state = new State();
  /** By file path; never persisted - a navigation's choice does not outlive the session. */
  private final Map<String, String> followedBuildFileByFile = new HashMap<>();

  @Inject
  public HaxeResolveContextStore(Project project) {
    this.project = project;
  }

  /** State tests exercise load/get/set without a project; no events fire then. */
  public HaxeResolveContextStore() {
    this.project = null;
  }

  public static HaxeResolveContextStore getInstance(Project project) {
    return project.getService(HaxeResolveContextStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.buildFileByFile == null) {
      state.buildFileByFile = new TreeMap<>();
    }
    this.state = state;
    HaxeResolveContextListener.Events.publish(project);
  }

  /**
   * A source file keeps its pin and its followed context when it, or a
   * folder above it, is moved or renamed, and both follow their moved build
   * file; whether anything changed.
   */
  public boolean moveFile(String oldPath, String newPath) {
    boolean changed = HaxeStoredPaths.moveKeys(state.buildFileByFile, oldPath, newPath);
    changed |= HaxeStoredPaths.moveKeys(followedBuildFileByFile, oldPath, newPath);
    changed |= HaxeStoredPaths.moveValues(state.buildFileByFile, oldPath, newPath);
    changed |= HaxeStoredPaths.moveValues(followedBuildFileByFile, oldPath, newPath);
    return changed;
  }

  /** The pinned build file's path, or null when the file follows the automatic choice. */
  @Nullable
  public String getPinnedBuildFile(VirtualFile file) {
    return state.buildFileByFile.get(file.getPath());
  }

  public void pin(VirtualFile file, String buildFilePath) {
    state.buildFileByFile.put(file.getPath(), buildFilePath);
    HaxeResolveContextListener.Events.publish(project);
  }

  /** Back to the automatic choice: drops the pin and the followed context alike. */
  public void unpin(VirtualFile file) {
    boolean pinned = state.buildFileByFile.remove(file.getPath()) != null;
    boolean followed = followedBuildFileByFile.remove(file.getPath()) != null;
    if (pinned || followed) {
      HaxeResolveContextListener.Events.publish(project);
    }
  }

  /** The build file a navigation gave the file for this session, or null. */
  @Nullable
  public String getFollowedBuildFile(VirtualFile file) {
    return followedBuildFileByFile.get(file.getPath());
  }

  public void follow(VirtualFile file, String buildFilePath) {
    followedBuildFileByFile.put(file.getPath(), buildFilePath);
    HaxeResolveContextListener.Events.publish(project);
  }
}
