package com.intellij.plugins.haxe.v2.buildtools;

import consulo.process.ExecutionException;
import consulo.project.ui.notification.Notification;
import consulo.project.ui.notification.NotificationAction;
import consulo.project.ui.notification.NotificationType;
import consulo.disposer.Disposable;
import consulo.ui.ex.action.AnActionEvent;
import consulo.application.ApplicationManager;
import consulo.project.Project;
import consulo.ui.ex.awt.MessageDialogBuilder;
import consulo.ui.ex.awt.Messages;
import com.intellij.plugins.haxe.HaxeBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * Once-per-session dedupe for the background-evaluation warning; doubles
 * as the project-lifetime parent for the app-bus trust subscription.
 * <p>
 * Consulo: top-level - the component binding generator does not handle nested classes (was HaxeProjectTrust.SessionState)
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeProjectTrustSession implements Disposable {
  final AtomicBoolean warned = new AtomicBoolean();

  @Override
  public void dispose() {
  }
}
