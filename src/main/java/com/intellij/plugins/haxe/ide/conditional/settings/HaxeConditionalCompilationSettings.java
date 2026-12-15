package com.intellij.plugins.haxe.ide.conditional.settings;

import consulo.application.ApplicationManager;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * Display of inactive conditional-compilation branches: how far their syntax
 * colors fade toward the editor background (0 = full colors, 100 = invisible).
 * The color scheme UI only holds color/effect attributes, so the numeric
 * strength lives here instead.
 */
@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
@Singleton
@State(name = "HaxeConditionalCompilationSettings", storages = @Storage("haxe-conditional-compilation.xml"))
public final class HaxeConditionalCompilationSettings
  implements PersistentStateComponent<HaxeConditionalCompilationSettings.State> {

  public static final class State {
    public int dimIntensityPercent = 40;
  }

  private State state = new State();

  public static HaxeConditionalCompilationSettings getInstance() {
    return ApplicationManager.getApplication().getService(HaxeConditionalCompilationSettings.class);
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
