package com.intellij.plugins.haxe.profiler;

import consulo.process.event.ProcessEvent;
import consulo.process.ProcessHandler;
import consulo.process.event.ProcessListener;
import consulo.project.ui.notification.Notification;
import consulo.project.ui.notification.NotificationGroup;
import consulo.haxe.HaxeNotificationGroups;
import consulo.platform.Platform;
import consulo.ui.UIAccess;
import consulo.localize.LocalizeValue;
import consulo.project.ui.notification.NotificationType;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import consulo.project.ui.notification.NotificationAction;

/**
 * The profiling lanes' user-facing outcome. {@link #watch} follows a run
 * whose dump file appears only on an orderly shutdown (a killed process,
 * including the IDE Stop button, produces nothing); the capture receivers
 * report through the shared helpers. An outcome lands in the run's profiler
 * tab when it has one, else in a notification.
 */
public final class HaxeProfilingNotifier {

  private HaxeProfilingNotifier() {
  }

  /**
   * {@code missingMessageKey}: a HaxeProfilerBundle key taking the exit code
   * as {0}; each lane explains its own dump rules. With a {@code session}
   * the outcome lands in its profiler tab instead of a notification.
   */
  public static void watch(Project project, ProcessHandler handler,
                           Path dumpPath, String missingMessageKey,
                           HaxeProfilerProcessUi.@Nullable Session session) {
    long startedAt = System.currentTimeMillis();
    handler.addProcessListener(new ProcessListener() {
      @Override
      public void processTerminated(ProcessEvent event) {
        notifyOutcome(project, dumpPath, startedAt, missingMessageKey, event.getExitCode(), session);
      }
    });
  }

  private static void notifyOutcome(Project project, Path dumpPath, long startedAt, String missingMessageKey,
                                    int exitCode, HaxeProfilerProcessUi.@Nullable Session session) {
    // a dump left behind by an EARLIER run must not read as this run's result
    if (writtenSince(dumpPath, startedAt)) {
      if (session != null) {
        session.dataReady();
      }
      else {
        String content = HaxeProfilerBundle.message("haxe.profiler.dump.written", dumpPath.toString());
        notifySnapshotReady(project, content, dumpPath);
      }
      return;
    }
    reportNothingCaptured(project, session, HaxeProfilerBundle.message(missingMessageKey, exitCode));
  }

  private static boolean writtenSince(Path dumpPath, long startedAt) {
    try {
      return Files.isRegularFile(dumpPath) && Files.getLastModifiedTime(dumpPath).toMillis() >= startedAt;
    }
    catch (IOException e) {
      return false;
    }
  }

  /** Announces a finished snapshot with an action opening it, or revealing the file where no profiler viewer exists. */
  public static void notifySnapshotReady(Project project, String content, Path snapshot) {
    Notification notification = group().createNotification(content, NotificationType.INFORMATION);
    HaxeProfilerSnapshotOpener opener = HaxeProfilerSnapshotOpener.getInstance();
    if (opener != null) {
      notification.addAction(NotificationAction.createExpiring(HaxeProfilerBundle.messageValue("haxe.profiler.dump.open"),
                                                               (event, expired) -> opener.open(project, snapshot)));
    }
    else {
      // Consulo: the platform's file-manager reveal instead of RevealFileAction
      notification.addAction(NotificationAction.create(LocalizeValue.localizeTODO("Reveal in File Manager"),
                                                       (event, shown) -> Platform.current().openFileInFileManager(snapshot, UIAccess.current())));
    }
    notification.notify(project);
  }

  /** Explains an empty capture in the run's profiler tab, or in a warning when the run has none. */
  public static void reportNothingCaptured(Project project, HaxeProfilerProcessUi.@Nullable Session session,
                                           String content) {
    if (session != null) {
      session.failed(content);
    }
    else {
      group().createNotification(content, NotificationType.WARNING).notify(project);
    }
  }

  /** The profiling notification group. */
  public static NotificationGroup group() {
    return HaxeNotificationGroups.PROFILER;
  }
}
