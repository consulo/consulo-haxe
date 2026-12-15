package com.intellij.plugins.haxe.profiler.bridge;

import consulo.execution.profiler.configuration.ProfilerConfigurationStateBase;
import org.jspecify.annotations.Nullable;

/**
 * The user-visible name every Haxe profiler configuration state carries.
 * <p>
 * Consulo: the platform persists the state as an XmlSerializer bean (name included), so
 * the settings are plain bean properties.
 */
public abstract class HaxeProfilerConfigurationStateBase extends ProfilerConfigurationStateBase {

  protected HaxeProfilerConfigurationStateBase(@Nullable String displayName) {
    setDisplayName(displayName);
  }
}
