package com.intellij.plugins.haxe.v2.runconfig;

import consulo.execution.BeforeRunTask;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildFileMoveTracker.Move;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildFileMoveTracker;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeStoredPaths;
import com.intellij.plugins.haxe.v2.testing.run.HaxeTestRunConfiguration;

import java.util.List;

/**
 * Keeps the build-file path of every Haxe action and test run configuration,
 * and of every Haxe before-run step, with its file when it, or a folder above
 * it, moves or is renamed. The stores have {@link HaxeBuildFileMoveTracker};
 * these paths live in the run manager's configurations instead.
 */
public final class HaxeRunConfigurationBuildFileTracker implements BulkFileListener {

  private final Project project;

  public HaxeRunConfigurationBuildFileTracker(Project project) {
    this.project = project;
  }

  @Override
  public void after(List<? extends VFileEvent> events) {
    if (project.isDisposed()) return;
    List<Move> moves = HaxeBuildFileMoveTracker.movesIn(events);
    if (moves.isEmpty()) return;
    for (RunnerAndConfigurationSettings settings : RunManager.getInstance(project).getAllSettings()) {
      for (Move move : moves) {
        follow(settings.getConfiguration(), move);
      }
    }
  }

  private static void follow(RunConfiguration configuration, Move move) {
    if (configuration instanceof HaxeActionRunConfiguration action) {
      action.setBuildFilePath(HaxeStoredPaths.moved(action.getBuildFilePath(), move.oldPath(), move.newPath()));
    }
    if (configuration instanceof HaxeTestRunConfiguration test) {
      test.setBuildFilePath(HaxeStoredPaths.moved(test.getBuildFilePath(), move.oldPath(), move.newPath()));
    }
    for (BeforeRunTask<?> task : configuration.getBeforeRunTasks()) {
      if (task instanceof HaxeActionBeforeRunTaskProvider.Task step) {
        step.setBuildFilePath(HaxeStoredPaths.moved(step.getBuildFilePath(), move.oldPath(), move.newPath()));
      }
    }
  }
}
