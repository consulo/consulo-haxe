package com.intellij.plugins.haxe.profiler.bridge;

import consulo.execution.profiler.configuration.ProfilerConfigurationState;

/** The user-visible name every Haxe profiler configuration state carries. */
public abstract class HaxeProfilerConfigurationStateBase implements ProfilerConfigurationState {

  private String displayName;

  protected HaxeProfilerConfigurationStateBase(String displayName) {
    this.displayName = displayName;
  }

  @Override
  public final String getDisplayName() {
    return displayName;
  }

  @Override
  public final void setDisplayName(String name) {
    displayName = name;
  }
}
