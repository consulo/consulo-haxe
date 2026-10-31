package com.intellij.plugins.haxe.v2.display;

import consulo.project.ui.notification.Notification;
import consulo.ide.impl.idea.notification.NotificationAction;
import consulo.project.ui.notification.NotificationGroup;
import com.intellij.notification.NotificationGroupManager;
import consulo.ui.NotificationType;
import consulo.ide.setting.ShowSettingsUtil;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.settings.ui.HaxeBuildToolsConfigurable;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;
import consulo.project.ui.notification.NotificationAction;

/**
 * Balloons of the compiler services - the one home of the {@code haxe.compiler}
 * notification group registered in plugin.xml. The "compiler unavailable"
 * notice shows once per project: a cause that stops completion stops
 * navigation too, so the two features share one notice, shown by whichever
 * runs into the cause first.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeCompilerNotifications {

  private static final String GROUP_ID = "haxe.compiler";

  private final Project project;
  private volatile boolean unavailabilityNotified;

  @Inject
  public HaxeCompilerNotifications(Project project) {
    this.project = project;
  }

  public static HaxeCompilerNotifications getInstance(Project project) {
    return project.getService(HaxeCompilerNotifications.class);
  }

  /** A warning balloon. */
  public void warn(String title, String content) {
    group().createNotification(title, content, NotificationType.WARNING).notify(project);
  }

  /**
   * The once-per-project "compiler unavailable" notice: the feature's title
   * and content, a Configure action opening the Build Tools page, and the
   * feature's own way back to the IDE ({@code useIdeKey} labels it,
   * {@code useIde} does it).
   */
  public void notifyUnavailableOnce(String titleKey,
                                    String contentKey,
                                    String configureKey,
                                    String useIdeKey,
                                    Runnable useIde) {
    if (unavailabilityNotified) return;
    unavailabilityNotified = true;
    Notification notification =
      group().createNotification(HaxeBundle.message(titleKey), HaxeBundle.message(contentKey), NotificationType.WARNING);
    notification.addAction(NotificationAction.createSimpleExpiring(
      HaxeBundle.message(configureKey),
      () -> ShowSettingsUtil.getInstance().showSettingsDialog(project, HaxeBuildToolsConfigurable.class)));
    notification.addAction(NotificationAction.createSimpleExpiring(HaxeBundle.message(useIdeKey), useIde));
    notification.notify(project);
  }

  public boolean unavailabilityNotifiedForTests() {
    return unavailabilityNotified;
  }

  /** Arms the once-per-project notice again; the shared light project otherwise keeps it fired between tests. */
  public void resetUnavailabilityNotificationForTests() {
    unavailabilityNotified = false;
  }

  private static NotificationGroup group() {
    return NotificationGroupManager.getInstance().getNotificationGroup(GROUP_ID);
  }
}
