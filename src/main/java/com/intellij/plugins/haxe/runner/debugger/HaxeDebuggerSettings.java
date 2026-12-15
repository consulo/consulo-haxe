package com.intellij.plugins.haxe.runner.debugger;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import jakarta.inject.Singleton;

/**
 * Project-level Haxe debugger settings (Settings | Build, Execution, Deployment | Haxe Debugger).
 */
@Singleton
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@State(name = "HaxeDebuggerSettings", storages = @Storage("haxeDebuggerSettings.xml"))
public final class HaxeDebuggerSettings implements PersistentStateComponent<HaxeDebuggerSettings.State> {

  public static final class State {
    /** Object labels via the object's own toString (HXCPP IntelliJ server only). */
    public boolean renderObjectsWithToString = false;
  }

  private State state = new State();

  public static HaxeDebuggerSettings getInstance(Project project) {
    return project.getInstance(HaxeDebuggerSettings.class);
  }

  public boolean isRenderObjectsWithToString() {
    return state.renderObjectsWithToString;
  }

  public void setRenderObjectsWithToString(boolean value) {
    state.renderObjectsWithToString = value;
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state;
  }
}
