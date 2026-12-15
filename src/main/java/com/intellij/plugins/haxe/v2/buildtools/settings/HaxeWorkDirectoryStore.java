package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Per-build-file working directory overrides (keyed by the file's path),
 * replacing the type-derived default of
 * {@link com.intellij.plugins.haxe.v2.buildtools.HaxeBuildWorkDirectories}.
 * Shares {@code .idea/haxeBuildConfig.xml} with the other build-config stores.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeWorkDirectories", storages = @Storage("haxeBuildConfig.xml"))
public final class HaxeWorkDirectoryStore implements PersistentStateComponent<HaxeWorkDirectoryStore.State> {

  public static final class State {
    public List<FileWorkDirectory> files = new ArrayList<>();
  }

  public static final class FileWorkDirectory {
    public String buildFilePath;
    public String workDirectory;
  }

  private final Project project;
  private State state = new State();

  @Inject
  public HaxeWorkDirectoryStore(Project project) {
    this.project = project;
  }

  public static HaxeWorkDirectoryStore getInstance(Project project) {
    return project.getService(HaxeWorkDirectoryStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.files == null) {
      state.files = new ArrayList<>();
    }
    this.state = state;
  }

  /**
   * A build file keeps its work directory when it, or a folder above it, is
   * moved or renamed, and a work directory inside a moved folder moves with
   * it; whether anything changed.
   */
  public boolean moveFile(String oldPath, String newPath) {
    boolean changed = false;
    for (FileWorkDirectory file : state.files) {
      String movedFile = HaxeStoredPaths.moved(file.buildFilePath, oldPath, newPath);
      changed |= !movedFile.equals(file.buildFilePath);
      file.buildFilePath = movedFile;
      if (file.workDirectory != null) {
        String movedDirectory = HaxeStoredPaths.moved(file.workDirectory, oldPath, newPath);
        changed |= !movedDirectory.equals(file.workDirectory);
        file.workDirectory = movedDirectory;
      }
    }
    return changed;
  }

  /** The stored override (absolute path), or null to use the type-derived default. */
  @Nullable
  public String getWorkDirectory(String buildFilePath) {
    return state.files.stream()
      .filter(file -> buildFilePath.equals(file.buildFilePath))
      .findFirst()
      .map(file -> StringUtil.nullize(file.workDirectory))
      .orElse(null);
  }

  /** Sets the override; null or blank clears it back to the default. */
  public void setWorkDirectory(String buildFilePath, @Nullable String workDirectory) {
    state.files.removeIf(file -> buildFilePath.equals(file.buildFilePath));
    if (!StringUtil.isEmptyOrSpaces(workDirectory)) {
      FileWorkDirectory entry = new FileWorkDirectory();
      entry.buildFilePath = buildFilePath;
      entry.workDirectory = workDirectory;
      state.files.add(entry);
    }
    HaxeBuildSettingsListener.Events.publisher(project).workDirectoryChanged(buildFilePath);
  }
}
