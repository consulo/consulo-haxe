package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.ui.notification.NotificationGroup;
import com.intellij.notification.NotificationGroupManager;
import consulo.ui.NotificationType;
import consulo.ui.ex.action.AnAction;
import consulo.project.Project;

/**
 * Balloon notifications for haxe tool commands - the one home of the
 * {@code haxe.command} notification group registered in plugin.xml.
 */
public final class HaxeCommandNotifications {

  private static final String GROUP_ID = "haxe.command";

  private HaxeCommandNotifications() {
  }

  public static void notify(Project project, String title, String content,
                            NotificationType type) {
    group().createNotification(title, content, type).notify(project);
  }

  /** Title-less balloon: the message is the whole notification. */
  public static void notify(Project project, String content, NotificationType type) {
    group().createNotification(content, type).notify(project);
  }

  /** Balloon carrying one action button (e.g. an install fix). */
  public static void notify(Project project, String title, String content,
                            NotificationType type, AnAction action) {
    group().createNotification(title, content, type)
      .addAction(action)
      .notify(project);
  }

  private static NotificationGroup group() {
    return NotificationGroupManager.getInstance().getNotificationGroup(GROUP_ID);
  }
}
