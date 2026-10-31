package com.intellij.plugins.haxe.v2.buildtools.libraries;

import consulo.project.ui.notification.NotificationType;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.Task;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCommandNotifications;
import org.jspecify.annotations.Nullable;

/**
 * The background haxelib mutations (install, set, remove) with the follow-up
 * every caller owes the user: a failure is reported under the action's title;
 * a success refreshes the project's libraries ({@link HaxeLibrarySync}) and
 * then runs the caller's own step on the EDT - a toast, a panel reload.
 */
public final class HaxelibMutations {

  /** A haxelib mutation on the task's thread: null on success, else the failure detail (see {@link HaxelibInstaller}). */
  @FunctionalInterface
  public interface Mutation {
    @Nullable
    String run(ProgressIndicator indicator);
  }

  private HaxelibMutations() {
  }

  /** Runs the mutation under the progress title; a failure is notified under {@code failureTitle}, a success synced and followed by {@code onSynced}. */
  public static void queue(Project project,
                           String progressTitle,
                           String failureTitle,
                           Mutation mutation,
                           @Nullable Runnable onSynced) {
    new Task.Backgroundable(project, progressTitle, true) {
      @Override
      public void run(ProgressIndicator indicator) {
        String failure = mutation.run(indicator);
        if (failure == null) {
          HaxeLibrarySync.sync(project, onSynced);
        }
        else {
          HaxeCommandNotifications.notify(project, failureTitle, failure, NotificationType.ERROR);
        }
      }
    }.queue();
  }

  /**
   * Installs the library in the background and announces the success once the
   * libraries are synced. {@code version} is the pinned version (null for the
   * latest), {@code resolvedVersion} the one haxelib currently selects - see
   * {@link HaxelibInstaller#install}.
   */
  public static void install(Project project, String name, @Nullable String version, @Nullable String resolvedVersion) {
    String progressTitle = HaxeBundle.message("haxe.toolwindow.install.library.progress", name);
    String failureTitle = HaxeBundle.message("haxe.toolwindow.install.library.failed", name);
    Mutation install = indicator -> HaxelibInstaller.install(project, name, version, resolvedVersion);
    queue(project, progressTitle, failureTitle, install, () -> notifyInstalled(project, name));
  }

  private static void notifyInstalled(Project project, String name) {
    String installed = HaxeBundle.message("haxe.toolwindow.install.library.success", name);
    HaxeCommandNotifications.notify(project, installed, NotificationType.INFORMATION);
  }
}
