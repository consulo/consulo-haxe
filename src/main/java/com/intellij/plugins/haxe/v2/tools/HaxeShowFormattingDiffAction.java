package com.intellij.plugins.haxe.v2.tools;

import consulo.ui.annotation.RequiredUIAccess;
import consulo.annotation.component.ActionImpl;
import consulo.diff.DiffContentFactory;
import consulo.diff.DiffManager;
import consulo.diff.content.DocumentContent;
import consulo.diff.request.SimpleDiffRequest;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.ProcessHandler;
import consulo.process.ProcessHandlerBuilder;
import consulo.process.util.CapturingProcessRunner;
import consulo.project.ui.notification.NotificationType;
import consulo.ui.ex.action.AnActionEvent;
import consulo.application.ApplicationManager;
import consulo.document.Document;
import consulo.document.FileDocumentManager;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.Task;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.*;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import consulo.process.util.ProcessOutput;

/**
 * Shows an IDE diff of the editor buffer against the formatter's output,
 * through the tool's stdin pipe mode - nothing touches the disk, and unsaved
 * changes are formatted as they are. The single {@code -s} argument only tells
 * the formatter which file the content belongs to for config discovery.
 */
@CustomLog
@ActionImpl(id = "Haxe.Tools.ShowFormattingDiff")
public final class HaxeShowFormattingDiffAction extends HaxeFileToolAction {

  public HaxeShowFormattingDiffAction() {
    super(HaxeBundle.messageValue("haxe.tools.show.formatting.diff.text"), HaxeBundle.messageValue("haxe.tools.show.formatting.diff.description"));
  }


  private static final int FORMAT_TIMEOUT_MS = 60_000;

  // the formatter's --stdin exit codes: 0 formatted, 1 formatting disabled for
  // the file, 2 format failure, 3 usage/path errors, -1 stdin read errors
  private static final int EXIT_FORMATTED = 0;
  private static final int EXIT_DISABLED = 1;

  @Override
  String configName() {
    return HaxeToolConfigs.FORMATTER_CONFIG_NAME;
  }

  @Override
  String toolHaxelib() {
    return HaxeToolConfigs.FORMATTER_HAXELIB;
  }

  @RequiredUIAccess
  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = haxeFile(e);
    VirtualFile configDirectory = configDirectory(e);
    if (project == null || file == null || configDirectory == null) return;
    Document document = FileDocumentManager.getInstance().getDocument(file);
    if (document == null) return;
    // the formatter is a haxelib the project may supply from its local repository - project code
    if (!HaxeProjectTrust.confirmForAction(project, HaxeBundle.message("haxe.trust.action.execute.command"))) return;

    String before = document.getText();
    String containerId = HaxeContainers.containerIdFor(project, file);
    String haxelib = haxelibFor(project, file);
    String title = HaxeBundle.message("haxe.tools.format.diff.progress", file.getName());
    String workDirectory = configDirectory.getPath();
    Task.Backgroundable.queue(project, LocalizeValue.of(title), true,
                              indicator -> formatAndShow(project, containerId, file, document, before, haxelib, workDirectory));
  }

  private static void formatAndShow(Project project, String containerId, VirtualFile file,
                                    Document document, String before, String haxelib,
                                    String workDirectory) {
    List<String> command =
      HaxeToolConfigs.toolCommand(haxelib, HaxeToolConfigs.FORMATTER_HAXELIB, List.of("--stdin"), List.of(file.getPath()));
    GeneralCommandLine commandLine = HaxeToolCommandLines.captured(project, containerId, command, workDirectory);

    ProcessOutput output;
    try {
      // Consulo: the platform's process handler plus a capturing runner (upstream: CapturingProcessHandler)
      ProcessHandler handler = ProcessHandlerBuilder.create(commandLine).build();
      feedStdin(handler.getProcessInput(), before);
      output = new CapturingProcessRunner(handler).runProcess(FORMAT_TIMEOUT_MS);
    }
    catch (Exception exception) {
      notifyFailure(project, file, exception.getMessage());
      return;
    }

    if (output.isTimeout()) {
      notifyFailure(project, file, HaxeBundle.message("haxe.tools.format.diff.timeout"));
      return;
    }
    if (output.getExitCode() == EXIT_DISABLED) {
      String message = HaxeBundle.message("haxe.tools.format.diff.disabled", file.getName());
      HaxeCommandNotifications.notify(project, diffTitle(file), message, NotificationType.INFORMATION);
      return;
    }
    if (output.getExitCode() != EXIT_FORMATTED) {
      notifyFailure(project, file, StringUtil.defaultIfEmpty(output.getStderr().trim(), output.getStdout().trim()));
      return;
    }

    // neko on windows can emit CRLF; documents are LF
    String formatted = StringUtil.convertLineSeparators(output.getStdout());
    if (formatted.strip().equals(before.strip())) {
      String message = HaxeBundle.message("haxe.tools.format.diff.clean", file.getName());
      HaxeCommandNotifications.notify(project, diffTitle(file), message, NotificationType.INFORMATION);
      return;
    }
    ApplicationManager.getApplication().invokeLater(() -> {
      if (project.isDisposed()) return;
      DiffContentFactory factory = DiffContentFactory.getInstance();
      DocumentContent current = factory.create(project, document);
      DocumentContent formattedContent = factory.create(project, formatted, file.getFileType());
      SimpleDiffRequest request = new SimpleDiffRequest(diffTitle(file), current, formattedContent,
                                                        HaxeBundle.message("haxe.tools.format.diff.current"),
                                                        HaxeBundle.message("haxe.tools.format.diff.formatted"));
      DiffManager.getInstance().showDiff(project, request);
    });
  }

  /** The pipe fills ahead of the pump; a writer thread keeps large buffers from deadlocking it. */
  private static void feedStdin(@Nullable OutputStream processInput, String content) {
    if (processInput == null) return;
    ApplicationManager.getApplication().executeOnPooledThread(() -> {
      try (processInput) {
        processInput.write(content.getBytes(StandardCharsets.UTF_8));
      }
      catch (IOException exception) {
        log.info("formatter stdin feed failed: " + exception.getMessage());
      }
    });
  }

  private static void notifyFailure(Project project, VirtualFile file, String message) {
    HaxeCommandNotifications.notify(project, diffTitle(file), message, NotificationType.ERROR);
  }

  private static String diffTitle(VirtualFile file) {
    return HaxeBundle.message("haxe.tools.format.diff.title", file.getName());
  }
}
