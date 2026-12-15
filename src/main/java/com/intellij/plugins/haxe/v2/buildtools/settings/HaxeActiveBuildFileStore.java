package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.List;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * The project's single active build file. A file's conditional compilation is
 * evaluated against the define context of the build it is analysed under (its
 * resolve context); the active build file is the fallback for files without
 * one, and the default build file of its container when that container has no
 * build command. Stored in {@code .idea/haxeBuildConfig.xml}.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeActiveBuildFiles", storages = @Storage("haxeBuildConfig.xml"))
public final class HaxeActiveBuildFileStore implements PersistentStateComponent<HaxeActiveBuildFileStore.State> {

  public static final class State {
    public String activeFile;
  }

  private final @Nullable Project project;
  private State state = new State();

  @Inject
  public HaxeActiveBuildFileStore(Project project) {
    this.project = project;
  }

  /** State tests exercise load/get/set without a project; no events fire then. */
  public HaxeActiveBuildFileStore() {
    this.project = null;
  }

  public static HaxeActiveBuildFileStore getInstance(Project project) {
    return project.getService(HaxeActiveBuildFileStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state;
    HaxeBuildSettingsListener.Events.publisher(project).stateLoaded();
  }

  /** The active build file stays active when it, or a folder above it, is moved or renamed; whether anything changed. */
  public boolean moveFile(String oldPath, String newPath) {
    if (state.activeFile == null) return false;
    String movedActive = HaxeStoredPaths.moved(state.activeFile, oldPath, newPath);
    boolean changed = !movedActive.equals(state.activeFile);
    state.activeFile = movedActive;
    return changed;
  }

  @Nullable
  public String getActiveFilePath() {
    return StringUtil.nullize(state.activeFile);
  }

  public void setActiveFile(String filePath) {
    state.activeFile = filePath;
    HaxeBuildSettingsListener.Events.publisher(project).activeBuildFileChanged();
  }

  /**
   * The project's active build file among all known build files: the stored choice
   * when it still exists, otherwise the only build file when there is exactly one
   * (a project with a single build file needs no explicit selection).
   */
  @Nullable
  public String resolveActivePath(List<String> candidatePaths) {
    String stored = getActiveFilePath();
    if (stored != null && candidatePaths.contains(stored)) {
      return stored;
    }
    return candidatePaths.size() == 1 ? candidatePaths.getFirst() : null;
  }
}
