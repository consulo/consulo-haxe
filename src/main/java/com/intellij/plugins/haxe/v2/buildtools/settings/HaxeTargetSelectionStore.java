package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.component.persist.StoragePathMacros;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.TreeMap;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Remembers the target platform the user picked per build file in the Haxe tool
 * window. Stored in the workspace file: target choice is a per-developer setting,
 * not project configuration.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeToolWindowTargets", storages = @Storage(StoragePathMacros.WORKSPACE_FILE))
public final class HaxeTargetSelectionStore implements PersistentStateComponent<HaxeTargetSelectionStore.State> {

  public static final class State {
    public Map<String, String> targetsByFile = new TreeMap<>();
  }

  private final @Nullable Project project;
  private State state = new State();

  @Inject
  public HaxeTargetSelectionStore(Project project) {
    this.project = project;
  }

  /** State tests exercise load/get/set without a project; no events fire then. */
  public HaxeTargetSelectionStore() {
    this.project = null;
  }

  public static HaxeTargetSelectionStore getInstance(Project project) {
    return project.getService(HaxeTargetSelectionStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.targetsByFile == null) {
      state.targetsByFile = new TreeMap<>();
    }
    this.state = state;
    HaxeBuildSettingsListener.Events.publisher(project).stateLoaded();
  }

  /** A build file keeps its selected target when it, or a folder above it, is moved or renamed; whether anything changed. */
  public boolean moveFile(String oldPath, String newPath) {
    return HaxeStoredPaths.moveKeys(state.targetsByFile, oldPath, newPath);
  }

  @Nullable
  public String getSelectedTargetId(VirtualFile buildFile) {
    return state.targetsByFile.get(buildFile.getPath());
  }

  public void setSelectedTargetId(VirtualFile buildFile, String targetId) {
    state.targetsByFile.put(buildFile.getPath(), targetId);
    HaxeBuildSettingsListener.Events.publisher(project).targetSelected(buildFile.getPath());
  }
}
