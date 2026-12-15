package com.intellij.plugins.haxe.v2.toolwindow;

import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.process.ProcessHandler;
import consulo.process.ProcessHandlerBuilder;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.RunContentDescriptor;
import consulo.execution.ui.RunContentManager;
import consulo.project.ui.notification.NotificationType;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCommandNotifications;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolCommandLines;
import com.intellij.plugins.haxe.v2.buildtools.HaxeUnsavedDocuments;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Runs a tool command with its output attached to a console in the Run tool window,
 * so compile errors and long-running processes are fully visible (the console picks
 * up the plugin's error filters, giving clickable file:line links). Must be called
 * on the EDT. Used by the tool window's execute button, compile command and tool
 * rows, and the file tool actions. The command runs with its container's SDK
 * folders on PATH.
 */
public final class HaxeConsoleCommandRunner {

  private HaxeConsoleCommandRunner() {
  }

  public static void run(Project project,
                         String containerId,
                         String presentableName,
                         List<String> command,
                         @Nullable String workDirectory) {
    run(project, containerId, presentableName, command, workDirectory, null);
  }

  /** Like {@link #run(Project, String, String, List, String)}; {@code onTerminated} runs after process exit (any thread). */
  public static void run(Project project,
                         String containerId,
                         String presentableName,
                         List<String> command,
                         @Nullable String workDirectory,
                         @Nullable Runnable onTerminated) {
    // the command comes from the project's build configuration - project code
    if (!HaxeProjectTrust.confirmForAction(project, HaxeBundle.message("haxe.trust.action.execute.command"))) {
      return;
    }
    HaxeUnsavedDocuments.saveAll();
    String effectiveWorkDirectory = workDirectory != null ? workDirectory : project.getBasePath();
    GeneralCommandLine commandLine = HaxeToolCommandLines.interactive(project, containerId, command, effectiveWorkDirectory);
    try {
      ProcessHandler processHandler = ProcessHandlerBuilder.create(commandLine).colored().killable().build();
      ProcessTerminatedListener.attach(processHandler);
      if (onTerminated != null) {
        processHandler.addProcessListener(new ProcessListener() {
          @Override
          public void processTerminated(ProcessEvent event) {
            onTerminated.run();
          }
        });
      }

      // the process handler itself prints the command line on startNotify
      ConsoleView console = TextConsoleBuilderFactory.getInstance()
        .createBuilder(project)
        .getConsole();

      console.attachToProcess(processHandler);

      RunContentDescriptor descriptor =
        new RunContentDescriptor(console, processHandler, console.getComponent(), presentableName, HaxeIcons.HAXE_LOGO);
      project.getInstance(RunContentManager.class).showRunContent(DefaultRunExecutor.getRunExecutorInstance(), descriptor);

      processHandler.startNotify();
    }
    catch (ExecutionException e) {
      String title = HaxeBundle.message("haxe.command.runner.failed", presentableName);
      HaxeCommandNotifications.notify(project, title, StringUtil.notNullize(e.getMessage()), NotificationType.ERROR);
    }
  }
}
