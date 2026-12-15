package com.intellij.plugins.haxe.v2.buildtools;

import consulo.localize.LocalizeValue;
import consulo.project.ui.notification.Notification;
import consulo.project.ui.notification.NotificationGroup;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;
import consulo.ui.ex.action.AnAction;
import consulo.project.Project;
import consulo.haxe.HaxeNotificationGroups;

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
    builder(type).title(LocalizeValue.of(title)).content(LocalizeValue.of(content)).notify(project);
  }

  /** Title-less balloon: the message is the whole notification. */
  public static void notify(Project project, String content, NotificationType type) {
    builder(type).content(LocalizeValue.of(content)).notify(project);
  }

  /** Balloon carrying one action button (e.g. an install fix). */
  public static void notify(Project project, String title, String content,
                            NotificationType type, AnAction action) {
    builder(type).title(LocalizeValue.of(title)).content(LocalizeValue.of(content))
      .addAction(action)
      .notify(project);
  }

  private static Notification.Builder builder(NotificationType type) {
    return NotificationService.getInstance().newOfType(group(), type);
  }

  private static NotificationGroup group() {
    return HaxeNotificationGroups.get(GROUP_ID);
  }
}
