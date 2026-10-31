package com.intellij.plugins.haxe.v2.buildtools;

import consulo.process.ExecutionException;
import com.intellij.ide.trustedProjects.TrustedProjects;
import com.intellij.ide.trustedProjects.TrustedProjectsListener;
import consulo.project.ui.notification.Notification;
import consulo.ide.impl.idea.notification.NotificationAction;
import consulo.ui.NotificationType;
import consulo.disposer.Disposable;
import consulo.ui.ex.action.AnActionEvent;
import consulo.application.ApplicationManager;
import consulo.project.Project;
import consulo.ide.impl.idea.openapi.ui.MessageDialogBuilder;
import com.intellij.plugins.haxe.HaxeBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import consulo.project.ui.notification.NotificationAction;
import consulo.ui.ex.awt.MessageDialogBuilder;

/**
 * The trust gate in front of everything that can execute PROJECT-AUTHORED
 * code — hxp scripts, {@code haxelib run lime|openfl|nme} tools from the
 * project's local repository, and any compile (macros run). Plain SDK-tool
 * reads (haxelib list/info/path, haxe --help) stay ungated.
 */
public final class HaxeProjectTrust {

  private HaxeProjectTrust() {
  }

  /** The bare check; callable from any thread. */
  public static boolean isTrusted(Project project) {
    return TrustedProjects.isProjectTrusted(project);
  }

  /**
   * The gate for AUTOMATIC evaluation (project open, indexing, resolve,
   * tool-window population): false when untrusted, and the FIRST refusal per
   * project session raises one warning notification with a Trust Project
   * action — every later refusal is silent. Callable from any thread.
   */
  public static boolean checkForBackgroundEvaluation(Project project) {
    if (isTrusted(project)) {
      return true;
    }
    SessionState state = project.getService(SessionState.class);
    if (state.warned.compareAndSet(false, true)) {
      ApplicationManager.getApplication().invokeLater(() -> notifyEvaluationDisabled(project));
    }
    return false;
  }

  /**
   * The gate for USER GESTURES (execute command, build, server start, dump
   * navigation): true when trusted, otherwise asks with a modal dialog and
   * grants trust project-wide on yes. The dialog is the whole error surface —
   * a "no" needs no follow-up balloon. EDT only.
   */
  public static boolean confirmForAction(Project project, String actionName) {
    if (isTrusted(project)) {
      return true;
    }
    boolean trusted = MessageDialogBuilder
      .yesNo(HaxeBundle.message("haxe.trust.dialog.title"),
             HaxeBundle.message("haxe.trust.dialog.message", actionName))
      .yesText(HaxeBundle.message("haxe.trust.dialog.trust"))
      .noText(HaxeBundle.message("haxe.trust.dialog.cancel"))
      .asWarning()
      .ask(project);
    if (trusted) {
      TrustedProjects.setProjectTrusted(project, true);
    }
    return trusted;
  }

  /**
   * The gate for a run configuration start, called from {@code getState}. The
   * platform does not block run configurations in an untrusted project. On the
   * EDT, where the platform starts configurations, the user is asked; on any
   * other thread only the trust state is checked. A refusal ends the launch
   * with the exception's message.
   */
  public static void requireTrustForRun(Project project) throws ExecutionException {
    boolean trusted = ApplicationManager.getApplication().isDispatchThread()
                      ? confirmForAction(project, HaxeBundle.message("haxe.trust.action.run.configuration"))
                      : isTrusted(project);
    if (!trusted) {
      throw new ExecutionException(HaxeBundle.message("haxe.trust.run.refused"));
    }
  }

  /** Runs {@code onTrusted} when THIS project becomes trusted; the subscription lives until project close. */
  public static void whenTrusted(Project project, Runnable onTrusted) {
    SessionState state = project.getService(SessionState.class);
    // the topic is app-level - a project-bus subscription would never see it
    ApplicationManager.getApplication().getMessageBus().connect(state)
      .subscribe(TrustedProjectsListener.TOPIC, new TrustedProjectsListener() {
        @Override
        public void onProjectTrusted(Project trusted) {
          if (trusted.equals(project)) {
            onTrusted.run();
          }
        }
      });
  }

  private static void notifyEvaluationDisabled(Project project) {
    if (project.isDisposed() || isTrusted(project)) {
      return;
    }
    NotificationAction trustAction =
      new NotificationAction(HaxeBundle.message("haxe.trust.notification.action")) {
        @Override
        public void actionPerformed(AnActionEvent e, Notification notification) {
          if (confirmForAction(project, HaxeBundle.message("haxe.trust.action.project.evaluation"))) {
            notification.expire();
          }
        }
      };
    String title = HaxeBundle.message("haxe.trust.notification.title");
    String content = HaxeBundle.message("haxe.trust.notification.content");
    HaxeCommandNotifications.notify(project, title, content, NotificationType.WARNING, trustAction);
  }

  /**
   * Once-per-session dedupe for the background-evaluation warning; doubles
   * as the project-lifetime parent for the app-bus trust subscription.
   */
  @ServiceAPI(ComponentScope.PROJECT)
  @ServiceImpl
  @Singleton
  static final class SessionState implements Disposable {
    final AtomicBoolean warned = new AtomicBoolean();

    @Override
    public void dispose() {
    }
  }
}
