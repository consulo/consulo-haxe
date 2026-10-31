package com.intellij.plugins.haxe.v2.buildtools;

import consulo.process.cmd.GeneralCommandLine;
import consulo.platform.Platform;
import consulo.platform.PlatformOperatingSystem;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Command lines for tool runs. Console runs go under a
 * pseudo-terminal: a tool that prompts through the console device (hxcpp's
 * {@code Sys.getChar}) only sees typed answers that way, a stdin pipe never
 * reaches it. Console mode keeps stderr separate and leaves the echo of
 * typed text to the console view. Console and captured runs alike carry
 * the lime tool's environment mirror ({@link LimeProjects#commandEnvironment}),
 * so every run packages air builds the same way, and put the container's
 * SDK folders first on PATH ({@link HaxeToolEnvironment}), so the tools
 * reach that SDK's haxelib and neko.
 */
public final class HaxeToolCommandLines {

  private HaxeToolCommandLines() {
  }

  public static GeneralCommandLine interactive(Project project,
                                               String containerId,
                                               List<String> command,
                                               @Nullable String workDirectory) {
    Path workingDirectory = workDirectory == null ? null : Path.of(workDirectory);
    // Consulo: the PTY (upstream PtyCommandLine) comes from the handler - build it with
    // ProcessHandlerBuilder.consoleType(ProcessConsoleType.EXTERNAL_EMULATION)
    GeneralCommandLine commandLine = new GeneralCommandLine(withResolvedExecutable(command))
      .withWorkingDirectory(workingDirectory)
      .withEnvironment(LimeProjects.commandEnvironment(command));
    return withContainerSdkOnPath(project, containerId, commandLine);
  }

  /**
   * A command line whose output the caller reads itself: the same executable
   * resolution and tool environment as {@link #interactive}, as a plain pipe
   * so stdin can be fed and stdout captured.
   */
  public static GeneralCommandLine captured(Project project,
                                            String containerId,
                                            List<String> command,
                                            @Nullable String workDirectory) {
    Path workingDirectory = workDirectory == null ? null : Path.of(workDirectory);
    GeneralCommandLine commandLine = new GeneralCommandLine(withResolvedExecutable(command))
      .withWorkingDirectory(workingDirectory)
      .withEnvironment(LimeProjects.commandEnvironment(command))
      .withCharset(StandardCharsets.UTF_8);
    return withContainerSdkOnPath(project, containerId, commandLine);
  }

  private static GeneralCommandLine withContainerSdkOnPath(Project project,
                                                           String containerId,
                                                           GeneralCommandLine commandLine) {
    return HaxeToolEnvironment.withSdkOnPath(commandLine, HaxeToolPathResolver.resolveSdk(project, containerId));
  }

  /**
   * On Windows a bare program name is resolved through PATH honoring PATHEXT:
   * a terminal launches "nme" (nme.bat) fine, but CreateProcess never tries
   * extensions and fails with error=2. Resolved here, at launch, so building
   * the tool window's model does not stat every PATH entry per command.
   */
  private static List<String> withResolvedExecutable(List<String> command) {
    if (command.isEmpty()) return command;
    List<String> resolved = new ArrayList<>(command);
    resolved.set(0, findExecutableInWindowsPath(command.getFirst()));
    return resolved;
  }

  // Consulo: PathEnvironmentVariableUtil has no findExecutableInWindowsPath
  private static String findExecutableInWindowsPath(String exePath) {
    PlatformOperatingSystem os = Platform.current().os();
    if (!os.isWindows() || exePath.indexOf('/') >= 0 || exePath.indexOf('\\') >= 0) return exePath;
    String path = os.getEnvironmentVariable("PATH");
    if (path == null) return exePath;
    String pathExt = os.getEnvironmentVariable("PATHEXT");
    List<String> extensions = new ArrayList<>();
    if (exePath.indexOf('.') >= 0) {
      extensions.add("");
    }
    else {
      for (String extension : (pathExt == null ? ".COM;.EXE;.BAT;.CMD" : pathExt).split(";")) {
        if (!extension.isBlank()) extensions.add(extension.trim().toLowerCase(Locale.ROOT));
      }
    }
    for (String entry : path.split(File.pathSeparator)) {
      if (entry.isBlank()) continue;
      for (String extension : extensions) {
        File candidate = new File(entry, exePath + extension);
        if (candidate.isFile()) return candidate.getPath();
      }
    }
    return exePath;
  }
}
