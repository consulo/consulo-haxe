/*
 * Copyright 2013-2026 consulo.io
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
package consulo.haxe;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.HaxeProjectBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.project.ui.notification.NotificationDisplayType;
import consulo.project.ui.notification.NotificationGroup;
import consulo.project.ui.notification.NotificationGroupContributor;

import java.util.List;
import java.util.function.Consumer;

/**
 * Consulo: the {@code <notificationGroup>} registrations of upstream plugin.xml.
 * Upstream's {@code NotificationGroupManager.getInstance().getNotificationGroup(id)} calls go through {@link #get(String)}.
 */
@ExtensionImpl
public class HaxeNotificationGroups implements NotificationGroupContributor {
    public static final NotificationGroup HAXELIB_WARNING =
        new NotificationGroup("haxe.haxelib.warning", HaxeBundle.messageValue("haxe.haxelib.library.dependencies"), NotificationDisplayType.BALLOON, true, null);
    public static final NotificationGroup HAXELIB_SYNC =
        new NotificationGroup("haxe.haxelib.sync", HaxeBundle.messageValue("haxe.haxelib.sync.notification.group"), NotificationDisplayType.NONE, true, null);
    public static final NotificationGroup COMMAND =
        new NotificationGroup("haxe.command", HaxeBundle.messageValue("haxe.command.notification.group"), NotificationDisplayType.BALLOON, true, null);
    public static final NotificationGroup COMPILER =
        new NotificationGroup("haxe.compiler", HaxeBundle.messageValue("haxe.compiler.notification.group"), NotificationDisplayType.BALLOON, true, null);
    public static final NotificationGroup DEBUGGER_LEGACY =
        new NotificationGroup("haxe.debugger.legacy", HaxeDebuggerBundle.messageValue("legacy.hxcpp.notification.group"), NotificationDisplayType.BALLOON, true, null);
    public static final NotificationGroup V1_MIGRATION =
        new NotificationGroup("haxe.v1.migration", HaxeProjectBundle.messageValue("haxe.v1.migration.group"), NotificationDisplayType.STICKY_BALLOON, true, null);
    public static final NotificationGroup PROFILER =
        new NotificationGroup("haxe.profiler", HaxeProfilerBundle.messageValue("haxe.profiler.notification.group"), NotificationDisplayType.BALLOON, true, null);

    private static final List<NotificationGroup> ALL = List.of(HAXELIB_WARNING, HAXELIB_SYNC, COMMAND, COMPILER, DEBUGGER_LEGACY, V1_MIGRATION, PROFILER);

    public static NotificationGroup get(String id) {
        for (NotificationGroup group : ALL) {
            if (group.getId().equals(id)) {
                return group;
            }
        }
        throw new IllegalArgumentException("Unknown notification group: " + id);
    }

    @Override
    public void contribute(Consumer<NotificationGroup> consumer) {
        ALL.forEach(consumer);
    }
}
