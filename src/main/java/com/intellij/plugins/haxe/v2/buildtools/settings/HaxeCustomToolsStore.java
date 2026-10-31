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
 * User-defined tools per container (keyed by container id): a name plus a
 * command line executed in the container's root directory. Tools are the
 * container-level sibling of {@link HaxeCustomActionsStore}'s per-build-file
 * actions and never participate in compile-command selection.
 * Shares {@code .idea/haxeBuildConfig.xml} with the other build-config stores.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeCustomTools", storages = @Storage("haxeBuildConfig.xml"))
public final class HaxeCustomToolsStore implements PersistentStateComponent<HaxeCustomToolsStore.State> {

  /** {@code workDirectory} may carry root variables; blank means the container root. */
  public record CustomTool(String name, String command, String workDirectory) {
  }

  public static final class State {
    public List<ContainerTools> containers = new ArrayList<>();
  }

  public static final class ContainerTools {
    public String ownerId;
    public List<ToolState> tools = new ArrayList<>();
  }

  public static final class ToolState {
    public String name;
    public String command = "";
    public String workDirectory = "";
  }

  private State state = new State();
  private final @Nullable Project project;

  @Inject
  public HaxeCustomToolsStore(Project project) {
    this.project = project;
  }

  /** State tests exercise the store without a project; no events fire then. */
  public HaxeCustomToolsStore() {
    this.project = null;
  }

  public static HaxeCustomToolsStore getInstance(Project project) {
    return project.getService(HaxeCustomToolsStore.class);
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
    state.containers.forEach(HaxeCustomToolsStore::sanitizeTools);
    this.state = state;
  }

  // Stored lists can carry foreign objects after a format change (type erasure) - drop them.
  private static void sanitizeTools(ContainerTools container) {
    if (container.tools == null) {
      container.tools = new ArrayList<>();
      return;
    }
    List<ToolState> cleaned = new ArrayList<>();
    for (Object entry : (List<?>)container.tools) {
      if (entry instanceof ToolState toolState && !StringUtil.isEmptyOrSpaces(toolState.name)) {
        cleaned.add(toolState);
      }
    }
    container.tools = cleaned;
  }

  /** The container's custom tools in creation order. */
  public List<CustomTool> getTools(String ownerId) {
    ContainerTools container = find(ownerId);
    if (container == null) return List.of();
    return container.tools.stream()
      .filter(tool -> !StringUtil.isEmptyOrSpaces(tool.name))
      .map(HaxeCustomToolsStore::toTool)
      .toList();
  }

  /** The container's custom tool by name, or null. */
  @Nullable
  public CustomTool findTool(String ownerId, String name) {
    return getTools(ownerId).stream()
      .filter(tool -> tool.name().equals(name))
      .findFirst()
      .orElse(null);
  }

  public void addTool(String ownerId, CustomTool tool) {
    ContainerTools container = getOrCreate(ownerId);
    container.tools.removeIf(existing -> tool.name().equals(existing.name));
    container.tools.add(toState(tool));
    HaxeBuildSettingsListener.Events.publisher(project).customToolsChanged(ownerId);
  }

  /** Replaces the tool named {@code oldName}, keeping its position. */
  public void updateTool(String ownerId, String oldName, CustomTool tool) {
    ContainerTools container = getOrCreate(ownerId);
    for (int i = 0; i < container.tools.size(); i++) {
      if (oldName.equals(container.tools.get(i).name)) {
        container.tools.set(i, toState(tool));
        HaxeBuildSettingsListener.Events.publisher(project).customToolsChanged(ownerId);
        return;
      }
    }
    container.tools.add(toState(tool));
    HaxeBuildSettingsListener.Events.publisher(project).customToolsChanged(ownerId);
  }

  public void removeTool(String ownerId, String name) {
    ContainerTools container = find(ownerId);
    if (container != null) {
      container.tools.removeIf(tool -> name.equals(tool.name));
    }
    HaxeBuildSettingsListener.Events.publisher(project).customToolsChanged(ownerId);
  }

  private static CustomTool toTool(ToolState toolState) {
    String command = StringUtil.notNullize(toolState.command);
    return new CustomTool(toolState.name, command, StringUtil.notNullize(toolState.workDirectory));
  }

  private static ToolState toState(CustomTool tool) {
    ToolState toolState = new ToolState();
    toolState.name = tool.name();
    toolState.command = tool.command();
    toolState.workDirectory = tool.workDirectory();
    return toolState;
  }

  @Nullable
  private ContainerTools find(String ownerId) {
    return state.containers.stream()
      .filter(container -> ownerId.equals(container.ownerId))
      .findFirst()
      .orElse(null);
  }

  private ContainerTools getOrCreate(String ownerId) {
    ContainerTools container = find(ownerId);
    if (container == null) {
      container = new ContainerTools();
      container.ownerId = ownerId;
      state.containers.add(container);
    }
    return container;
  }
}
