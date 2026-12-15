package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildSettingsListener;

import java.util.EventListener;
import consulo.annotation.component.TopicAPI;
import consulo.annotation.component.ComponentScope;

/**
 * Something was observed or computed about the build: a build file changed
 * on disk, a library sync or a build-tool evaluation finished, a failure
 * was recorded, the module workspace was written. A user changing a setting
 * is not an event; that arrives through {@link HaxeBuildSettingsListener}.
 * Events are delivered on the publisher's thread, often a background one,
 * so a consumer that touches UI or PSI dispatches first.
 */
// Consulo: topics are the listener classes themselves
@TopicAPI(ComponentScope.PROJECT)
public interface HaxeBuildEventListener extends EventListener {

  /**
   * A build file, or a file one includes, was saved to disk. Autosave fires
   * this, so no consumer starts a process on it: the "Load changes" banner
   * is the user's trigger for that.
   */
  default void buildFileContentChanged(String path) {
    anyBuildEvent();
  }

  /** A file with a build-file extension appeared in the project: created, copied, or moved or renamed to this path. */
  default void buildFileAdded(String path) {
    anyBuildEvent();
  }

  /** A build file left the path: deleted, or moved or renamed away. */
  default void buildFileDeleted(String path) {
    anyBuildEvent();
  }

  /** A library sync run finished, whether or not it changed anything. */
  default void librariesSynced() {
    anyBuildEvent();
  }

  /** A lime, openfl or nme tool run for the build file finished and its result is cached. */
  default void evaluationLanded(String buildFilePath) {
    anyBuildEvent();
  }

  /** Module libraries or SDK entries were written to the project model. */
  default void workspaceApplied() {
    anyBuildEvent();
  }

  /**
   * A build-tool or compiler-context failure appeared, changed or cleared;
   * {@code key} is the build file or container it belongs to.
   */
  default void failureRecorded(String key) {
    anyBuildEvent();
  }

  /** Sync or Purge dropped every tool evaluation and compiler-derived cache; derived views start over. */
  default void derivedCachesCleared() {
    anyBuildEvent();
  }

  /** Every method above lands here unless overridden: one place for a consumer that reacts to every event. */
  default void anyBuildEvent() {
  }

  // Consulo: a topic interface may hold only void methods, so the static helpers live in a nested class
  final class Events {
    private Events() {
    }

    /** A listener reacting the same way to every event. */
    public static HaxeBuildEventListener onAny(Runnable reaction) {
      return new HaxeBuildEventListener() {
        @Override
        public void anyBuildEvent() {
          reaction.run();
        }
      };
    }

    public static HaxeBuildEventListener publisher(Project project) {
      return project.getMessageBus().syncPublisher(HaxeBuildEventListener.class);
    }
  }
}
