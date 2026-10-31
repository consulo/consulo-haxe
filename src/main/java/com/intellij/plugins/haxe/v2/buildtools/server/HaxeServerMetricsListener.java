package com.intellij.plugins.haxe.v2.buildtools.server;
import consulo.annotation.component.TopicAPI;
import consulo.annotation.component.ComponentScope;


/**
 * Project message bus topic for request-statistics changes: a request was
 * sent or answered, or a server's counters were reset. Delivered on the
 * thread that made the change, as often as requests go out; a UI subscriber
 * coalesces its refresh.
 */
@FunctionalInterface
// Consulo: topics are the listener classes themselves
@TopicAPI(ComponentScope.PROJECT)
public interface HaxeServerMetricsListener {


  void metricsChanged();

  /** A request to the server failed: its method, how long it took and why. Delivered on the requesting thread. */
  default void requestFailed(String serverId, String method, long millis, String reason) {
  }
}
