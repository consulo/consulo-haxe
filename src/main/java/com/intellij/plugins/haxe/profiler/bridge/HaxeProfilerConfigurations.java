package com.intellij.plugins.haxe.profiler.bridge;

import consulo.application.Application;
import consulo.execution.executor.Executor;
import consulo.execution.profiler.DefaultProfilerExecutorGroup;
import consulo.execution.profiler.ProfilerExecutorSettings;
import consulo.execution.profiler.configuration.ProfilerConfigurationState;
import consulo.execution.profiler.configuration.ProfilerConfigurationTypeBase;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Lookup of registered profiler configuration states. Each named profiler
 * configuration is one child executor of the Run-with-Profiler group, so
 * behavior follows the LAUNCHING executor's state; the by-type form is the
 * fallback for contexts without one (display, no-executor defaults).
 */
public final class HaxeProfilerConfigurations {

  private HaxeProfilerConfigurations() {
  }

  /** The state the launching profiler executor carries, or null when the executor is not a profiler entry. */
  @Nullable
  public static ProfilerConfigurationState stateFor(Executor executor) {
    return stateForExecutor(executor.getId());
  }

  /** The id-keyed form of {@link #stateFor(Executor)} for callers holding only the executor id. */
  @Nullable
  public static ProfilerConfigurationState stateForExecutor(String executorId) {
    DefaultProfilerExecutorGroup group = DefaultProfilerExecutorGroup.getInstance();
    ProfilerExecutorSettings settings = group == null ? null : group.getRegisteredSettings(executorId);
    return settings == null ? null : settings.getState();
  }

  /** The ids of the registered Haxe profiler configuration types serving the lane. */
  public static Set<String> typeIdsFor(HaxeProfilableRunConfiguration.Lane lane) {
    Set<String> ids = new HashSet<>();
    Application.get().getExtensionPoint(ProfilerConfigurationTypeBase.class).forEach(type -> {
      if (type instanceof HaxeProfilerConfigurationTypeBase<?> haxeType && haxeType.lane() == lane) {
        ids.add(type.getId());
      }
    });
    return ids;
  }

  /** The type's FIRST registered state, or its template when none is registered yet. */
  public static ProfilerConfigurationState stateFor(String configurationTypeId) {
    DefaultProfilerExecutorGroup group = DefaultProfilerExecutorGroup.getInstance();
    if (group != null) {
      for (Executor child : group.childExecutors()) {
        ProfilerExecutorSettings settings = group.getRegisteredSettings(child.getId());
        if (settings != null && settings.getState().getConfigurationTypeId().equals(configurationTypeId)) {
          return settings.getState();
        }
      }
    }
    return templateFor(configurationTypeId);
  }

  /** The registered configuration type's template state. */
  private static ProfilerConfigurationState templateFor(String configurationTypeId) {
    ProfilerConfigurationTypeBase<?> type = ProfilerConfigurationTypeBase.findById(configurationTypeId);
    if (type == null) {
      throw new IllegalArgumentException("unknown profiler configuration type " + configurationTypeId);
    }
    return type.getTemplateState();
  }
}
