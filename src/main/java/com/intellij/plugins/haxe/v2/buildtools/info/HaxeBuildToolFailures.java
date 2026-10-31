package com.intellij.plugins.haxe.v2.buildtools.info;

import consulo.process.local.ProcessOutput;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeLastFailures;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;
import consulo.process.util.ProcessOutput;

/**
 * The last failed build-tool evaluation per build file path. An
 * {@code nme prepare} or {@code lime display} that exits with an error leaves
 * the file at its raw parse (defines, libraries and class paths without the
 * tool's view), which silently degrades analysis. The tool window marks the
 * build file row with the failure.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeBuildToolFailures extends HaxeLastFailures {

  @Inject
  public HaxeBuildToolFailures(Project project) {
    super(project);
  }

  public static HaxeBuildToolFailures getInstance(Project project) {
    return project.getService(HaxeBuildToolFailures.class);
  }

  /** The failure text for a tool run that timed out or exited with an error: the tool's first stderr line. */
  static String failureOf(String tool, ProcessOutput output) {
    String detail = output.isTimeout()
                    ? HaxeBundle.message("haxe.toolwindow.build.file.tool.timeout")
                    : HaxeProjectInfoCache.firstErrorLine(output);
    return HaxeBundle.message("haxe.toolwindow.build.file.tool.failed", tool, detail);
  }

  /** The failure text for a tool that could not be started. */
  static String failureOf(String tool, Exception e) {
    return HaxeBundle.message("haxe.toolwindow.build.file.tool.failed", tool, e.getMessage());
  }
}
