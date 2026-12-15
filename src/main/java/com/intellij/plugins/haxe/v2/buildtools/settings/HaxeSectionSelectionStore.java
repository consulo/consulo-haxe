package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.component.persist.StoragePathMacros;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Remembers which {@code --next} compilation section of an hxml the user works
 * against — the section the tool window shows and tests/libraries follow.
 * Stored by section IDENTITY (see {@code HxmlFileParser.sectionIds}), so the
 * choice sticks to the same section while the chain is edited; a selection
 * whose section disappears falls back to the FIRST section, matching the
 * compiler's own display mode. Workspace file: a per-developer setting, like
 * the target choice it mirrors.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeToolWindowSections", storages = @Storage(StoragePathMacros.WORKSPACE_FILE))
public final class HaxeSectionSelectionStore implements PersistentStateComponent<HaxeSectionSelectionStore.State> {

  public static final class State {
    public Map<String, String> sectionsByFile = new TreeMap<>();
  }

  private final @Nullable Project project;
  private State state = new State();

  @Inject
  public HaxeSectionSelectionStore(Project project) {
    this.project = project;
  }

  /** State tests exercise load/get/set without a project; no events fire then. */
  public HaxeSectionSelectionStore() {
    this.project = null;
  }

  public static HaxeSectionSelectionStore getInstance(Project project) {
    return project.getService(HaxeSectionSelectionStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.sectionsByFile == null) {
      state.sectionsByFile = new TreeMap<>();
    }
    this.state = state;
    HaxeBuildSettingsListener.Events.publisher(project).stateLoaded();
  }

  /** A build file keeps its selected section when it, or a folder above it, is moved or renamed; whether anything changed. */
  public boolean moveFile(String oldPath, String newPath) {
    return HaxeStoredPaths.moveKeys(state.sectionsByFile, oldPath, newPath);
  }

  /** The selected section's index among the given identities; the first section when nothing (or a removed section) is stored. */
  public int getSelectedSection(VirtualFile buildFile, List<String> sectionIds) {
    String stored = state.sectionsByFile.get(buildFile.getPath());
    if (stored == null) return 0;
    int index = sectionIds.indexOf(stored);
    return index < 0 ? 0 : index;
  }

  public void setSelectedSection(VirtualFile buildFile, String sectionId) {
    state.sectionsByFile.put(buildFile.getPath(), sectionId);
    HaxeBuildSettingsListener.Events.publisher(project).sectionSelected(buildFile.getPath());
  }
}
