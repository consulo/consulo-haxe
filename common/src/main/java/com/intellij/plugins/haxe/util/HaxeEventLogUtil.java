/*
 * Copyright 2018 Eric Bishton
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.util;

import consulo.haxe.HaxeNotificationGroups;
import consulo.localize.LocalizeValue;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;

/**
 * Sends user notifications to the event log.
 */
public class HaxeEventLogUtil {

  private HaxeEventLogUtil() {}

  /**
   * Posts/displays a user message to the event log.
   *
   * @param id - notification group id, see {@link HaxeNotificationGroups}.
   */
  private static void sendToEventLog(String id, String title, NotificationType type, String... details) {
    NotificationService.getInstance()
      .newOfType(HaxeNotificationGroups.get(id), type)
      .title(LocalizeValue.of(title))
      .content(LocalizeValue.of(concat(details)))
      .notify(null);
  }

  /**
   * Post/display an error message to the event log.  This *WILL* force the event log to open.
   *
   * @param id - notification group id, see {@link HaxeNotificationGroups}.
   * @param title
   * @param details
   */
  public static void error(String id, String title, String... details) {
    sendToEventLog(id, title, NotificationType.ERROR, details);
  }

  /**
   * Post/display a warning message to the event log.  Does NOT force the event log to open.
   *
   * @param id - notification group id, see {@link HaxeNotificationGroups}.
   * @param title
   * @param details
   */
  public static void warn(String id, String title, String... details) {
    sendToEventLog(id, title, NotificationType.WARNING, details);
  }

  /**
   * Post/display an informational message to the event log.  Does NOT force the event log to open.
   *
   * @param id - notification group id, see {@link HaxeNotificationGroups}.
   * @param title
   * @param details
   */
  public static void info(String id, String title, String... details) {
    sendToEventLog(id, title, NotificationType.INFORMATION, details);
  }

  /**
   * Formats the details for display.
   *
   * @param details
   * @return
   */
  private static String concat(String... details) {
    return String.join(" ", details);
  }
}
