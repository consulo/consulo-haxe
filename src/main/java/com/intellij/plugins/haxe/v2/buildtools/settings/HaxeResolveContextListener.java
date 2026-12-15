package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.project.Project;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.TopicAPI;
import consulo.annotation.component.ComponentScope;

/**
 * Fired on the project bus when a file's resolve-context choice changes (a
 * pin, "Select automatically", a navigation carrying its context over). Only
 * the views showing the choice listen; build-configuration consumers do not
 * hear it, since a context choice changes no build setting.
 */
// Consulo: topics are the listener classes themselves
@TopicAPI(ComponentScope.PROJECT)
public interface HaxeResolveContextListener {

  void resolveContextChanged();

  /** Consulo: the topic processor treats every interface method as a topic method, statics included. */
  final class Events {
    private Events() {
    }

    /** Announces a choice; a store built without a project (state tests) announces nothing. */
    public static void publish(@Nullable Project project) {
      if (project != null) {
        project.getMessageBus().syncPublisher(HaxeResolveContextListener.class).resolveContextChanged();
      }
    }
  }
}
