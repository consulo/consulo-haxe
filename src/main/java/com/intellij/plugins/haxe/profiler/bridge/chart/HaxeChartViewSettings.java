package com.intellij.plugins.haxe.profiler.bridge.chart;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.component.persist.StoragePathMacros;
import consulo.project.Project;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * The user's Call Chart arrangement — band order, band heights and collapsed
 * bands, keyed the way the chart keys its bands ("curve:Small Object Heap",
 * "marker:Frames", "events"); lane visibility keyed by the tab's lane ids
 * ("frames", "gc", "events", "curve:MEMORY"); whether the details pane is
 * collapsed. A per-user preference, so it lives in the workspace file,
 * never in shared project settings.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeProfilerChartView", storages = @Storage(StoragePathMacros.WORKSPACE_FILE))
public final class HaxeChartViewSettings implements PersistentStateComponent<HaxeChartViewSettings.State> {

  public static class State {
    public List<String> bandOrder = new ArrayList<>();
    public Map<String, Integer> bandHeights = new HashMap<>();
    public List<String> collapsedBands = new ArrayList<>();
    public Map<String, Boolean> laneVisibility = new HashMap<>();
    public boolean detailsCollapsed;
  }

  private State state = new State();

  static HaxeChartViewSettings getInstance(Project project) {
    return project.getService(HaxeChartViewSettings.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state;
  }

  List<String> bandOrder() {
    return List.copyOf(state.bandOrder);
  }

  Map<String, Integer> bandHeights() {
    return Map.copyOf(state.bandHeights);
  }

  List<String> collapsedBands() {
    return List.copyOf(state.collapsedBands);
  }

  void update(List<String> bandOrder, Map<String, Integer> bandHeights,
              List<String> collapsedBands) {
    state.bandOrder = new ArrayList<>(bandOrder);
    state.bandHeights = new HashMap<>(bandHeights);
    state.collapsedBands = new ArrayList<>(collapsedBands);
  }

  /** Explicit lane show/hide choices; a lane without an entry falls back to its data-driven default. */
  Map<String, Boolean> laneVisibility() {
    return Map.copyOf(state.laneVisibility);
  }

  void updateLaneVisibility(Map<String, Boolean> visibility) {
    state.laneVisibility = new HashMap<>(visibility);
  }

  boolean isDetailsCollapsed() {
    return state.detailsCollapsed;
  }

  void setDetailsCollapsed(boolean collapsed) {
    state.detailsCollapsed = collapsed;
  }
}
