package com.intellij.plugins.haxe.v2.toolwindow;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.component.persist.StoragePathMacros;
import consulo.project.Project;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * Per-developer UI state of the Haxe tool window, stored in the workspace file
 * — the same persistence home the Maven and Gradle tool windows use for their
 * tree state. Holds the expanded-row chain keys the panel maintains across
 * rebuilds; the platform's TreeState is not used because it matches rows by
 * their rendered text, which here carries volatile parts (counts, the active
 * marker).
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeToolWindowUiState", storages = @Storage(StoragePathMacros.WORKSPACE_FILE))
public final class HaxeToolWindowUiState implements PersistentStateComponent<HaxeToolWindowUiState.State> {

  /** The kinds of empty row the toolbar filter can hide. */
  public enum EmptyRows { MODULES, NODES }

  public static final class State {
    public List<String> expandedKeys = new ArrayList<>();
    public boolean hideEmptyModules;
    public boolean hideEmptyNodes;
  }

  private State state = new State();

  public static HaxeToolWindowUiState getInstance(Project project) {
    return project.getService(HaxeToolWindowUiState.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.expandedKeys == null) {
      state.expandedKeys = new ArrayList<>();
    }
    this.state = state;
  }

  public boolean isHiding(EmptyRows rows) {
    return switch (rows) {
      case MODULES -> state.hideEmptyModules;
      case NODES -> state.hideEmptyNodes;
    };
  }

  public void setHiding(EmptyRows rows, boolean hide) {
    switch (rows) {
      case MODULES -> state.hideEmptyModules = hide;
      case NODES -> state.hideEmptyNodes = hide;
    }
  }

  /** Empty when nothing was saved yet — the panel then applies its default expansion. */
  public Set<String> getExpandedKeys() {
    return Set.copyOf(state.expandedKeys);
  }

  public void setExpandedKeys(Collection<String> keys) {
    List<String> sorted = new ArrayList<>(keys);
    Collections.sort(sorted);
    state.expandedKeys = sorted;
  }
}
