package com.intellij.plugins.haxe.v2.buildtools.info;

import consulo.process.util.ProcessOutput;
import consulo.application.ApplicationManager;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import consulo.application.util.concurrent.AppExecutorUtil;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import consulo.process.util.ProcessOutput;

/**
 * The caching/scheduling skeleton of the project info services
 * ({@link HaxeLimeProjectInfoService}, {@link HaxeNmeProjectInfoService}):
 * evaluations cached per (file, target, toolchain) key and run on a bounded
 * single-thread executor. Callers get the cached value at once (possibly
 * stale, possibly null on the first ask). A landed refresh is announced as
 * {@link HaxeBuildEventListener#evaluationLanded}; a caller that must react
 * to its own request, such as the library sync's follow-up run, also passes
 * a callback. A value leaving the cache (replaced, invalidated, cleared)
 * passes through the evict hook.
 */
final class HaxeProjectInfoCache<V> {

  // unsettled evaluations retry this many times (per file revision) before
  // the result is accepted as final - keeps transient tool failures from
  // sticking without allowing refresh loops
  private static final int MAX_ATTEMPTS = 3;

  /** The callback of a caller that only follows the event; one shared instance, so a key registers it once. */
  static final Runnable NO_CALLBACK = () -> { };

  record Key(String filePath, String targetFlag, String haxelibPath) {
  }

  /** One evaluation's result; {@code settled} = final for the file revision, never re-attempted. */
  record Outcome<V>(@Nullable V value, boolean settled) {
  }

  private record CacheValue<V>(long modificationStamp, @Nullable V value, boolean settled, int attempts) {
  }

  private final Project project;
  private final Consumer<V> onEvict;

  private final Map<Key, CacheValue<V>> cache = new ConcurrentHashMap<>();
  private final Set<Key> inFlight = ConcurrentHashMap.newKeySet();

  // callbacks waiting on an in-flight evaluation, held by identity: a caller
  // re-asking with the SAME Runnable before it lands is called back once; a
  // fresh lambda per ask is called back once per ask
  private final Map<Key, Set<Runnable>> pendingCallbacks = new ConcurrentHashMap<>();
  private final ExecutorService executor;

  HaxeProjectInfoCache(Project project, String executorName, @Nullable Consumer<V> onEvict) {
    this.project = project;
    this.onEvict = onEvict != null ? onEvict : ignored -> { };
    this.executor = AppExecutorUtil.createBoundedApplicationPoolExecutor(executorName, 1);
  }

  /**
   * The key's cached value, or null when not resolved (yet). Schedules the
   * evaluation on the executor when the cache is stale; {@code onUpdated}
   * fires on the EDT after the run completes - pass a long-lived instance,
   * callbacks are kept by identity.
   */
  @Nullable
  V getCachedOrSchedule(Key key,
                        long stamp,
                        Supplier<Outcome<V>> evaluation,
                        Runnable onUpdated) {

    CacheValue<V> cached = cache.get(key);
    boolean fresh = cached != null && cached.modificationStamp() == stamp;

    if (fresh && (cached.settled() || cached.attempts() >= MAX_ATTEMPTS)) {
      return cached.value();
    }

    schedule(key, stamp, fresh ? cached.attempts() : 0, evaluation, onUpdated);
    // serve the stale value while the refresh runs
    return cached != null ? cached.value() : null;
  }

  /** Drops every cached evaluation of one build file (all targets/toolchains), forcing a re-run on the next ask. */
  void invalidate(String filePath) {
    cache.entrySet().removeIf(entry -> {
      boolean matches = entry.getKey().filePath().equals(filePath);
      if (matches) {
        evict(entry.getValue());
      }
      return matches;
    });
  }

  void clear() {
    cache.values().forEach(this::evict);
    cache.clear();
  }

  void shutdown() {
    executor.shutdownNow();
    clear();
  }

  /** Blocks until the evaluations queued so far have run; the executor runs them one at a time, in order. */
  void awaitQueuedEvaluations(long timeoutMillis) throws Exception {
    executor.submit(() -> { }).get(timeoutMillis, TimeUnit.MILLISECONDS);
  }

  private void schedule(Key key,
                        long stamp,
                        int previousAttempts,
                        Supplier<Outcome<V>> evaluation,
                        Runnable onUpdated) {
    pendingCallbacks.computeIfAbsent(key, ignored -> new CopyOnWriteArraySet<>()).add(onUpdated);
    if (!inFlight.add(key)) {
      // an evaluation is already running; it fires the callback registered above
      return;
    }

    executor.execute(() -> {
      Set<Runnable> callbacks;
      try {
        Outcome<V> outcome = evaluation.get();
        CacheValue<V> replaced = cache.put(key, new CacheValue<>(stamp, outcome.value(), outcome.settled(), previousAttempts + 1));
        evict(replaced);
      }
      finally {
        // callbacks drained BEFORE the in-flight flag drops: an ask arriving in
        // between re-registers and starts a fresh evaluation of its own
        callbacks = pendingCallbacks.remove(key);
        inFlight.remove(key);
      }
      Set<Runnable> toRun = callbacks != null ? callbacks : Set.of();
      ApplicationManager.getApplication().invokeLater(() -> {
        if (!project.isDisposed()) {
          HaxeBuildEventListener.Events.publisher(project).evaluationLanded(key.filePath());
          toRun.forEach(Runnable::run);
        }
      });
    });
  }

  private void evict(@Nullable CacheValue<V> value) {
    if (value != null && value.value() != null) {
      onEvict.accept(value.value());
    }
  }

  /** The first stderr line of a failed tool run, or its exit code - log material. */
  static String firstErrorLine(ProcessOutput output) {
    return output.getStderr().lines().findFirst().orElse("exit code " + output.getExitCode());
  }
}
