package com.intellij.plugins.haxe.model.evaluator;

import consulo.disposer.Disposable;
import consulo.project.Project;
import consulo.application.util.LowMemoryWatcher;
import com.intellij.plugins.haxe.lang.psi.HaxeParameter;
import com.intellij.plugins.haxe.model.type.ResultHolder;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.inject.Singleton;
import consulo.annotation.component.ServiceImpl;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ComponentScope;

/**
 * Project-scoped memo of untyped-parameter probe outcomes
 * (see {@link HaxeUntypedParameterInference}), including clean misses.
 * Holds PSI strongly, so its lifetime matches the sibling evaluator caches:
 * cleared on every PSI change ({@link HaxeExpressionEvaluatorCacheChangeListener}),
 * on low memory, and dropped with the project.
 */
@Singleton
@ServiceImpl
@ServiceAPI(ComponentScope.PROJECT)
public final class HaxeUntypedParameterBindingCache implements Disposable {

  private final Map<HaxeParameter, Optional<ResultHolder>> bindings = new ConcurrentHashMap<>();
  private final LowMemoryWatcher watcher = LowMemoryWatcher.register(this::clearCaches);

  public static HaxeUntypedParameterBindingCache getInstance(Project project) {
    return project.getService(HaxeUntypedParameterBindingCache.class);
  }

  Map<HaxeParameter, Optional<ResultHolder>> bindings() {
    return bindings;
  }

  public void clearCaches() {
    bindings.clear();
  }

  @Override
  public void dispose() {
    watcher.stop();
    bindings.clear();
  }
}
