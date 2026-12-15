package com.intellij.plugins.haxe.v2.runconfig;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.execution.BeforeRunTask;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildFileMoveTracker.Move;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildFileMoveTracker;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeStoredPaths;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the build-file path of every Haxe action and test run configuration,
 * and of every Haxe before-run step, with its file when it, or a folder above
 * it, moves or is renamed. The stores have {@link HaxeBuildFileMoveTracker};
 * these paths live in the run manager's configurations instead.
 * <p>
 * Consulo: VFS events are an application-level topic - this follows the moves
 * in every open project (upstream: a project listener).
 */
@TopicImpl(ComponentScope.APPLICATION)
public final class HaxeRunConfigurationBuildFileTracker implements BulkFileListener {

  private final ProjectManager projectManager;

  @Inject
  public HaxeRunConfigurationBuildFileTracker(ProjectManager projectManager) {
    this.projectManager = projectManager;
  }

  @Override
  public void after(List<? extends VFileEvent> events) {
    List<Move> moves = HaxeBuildFileMoveTracker.movesIn(events);
    if (moves.isEmpty()) return;
    for (Project project : projectManager.getOpenProjects()) {
      if (project.isDisposed()) continue;
      RunManager runManager = RunManager.getInstance(project);
      for (RunnerAndConfigurationSettings settings : runManager.getAllSettings()) {
        for (Move move : moves) {
          follow(runManager, settings.getConfiguration(), move);
        }
      }
    }
  }

  private static void follow(RunManager runManager, RunConfiguration configuration, Move move) {
    if (configuration instanceof HaxeActionRunConfiguration action) {
      action.setBuildFilePath(HaxeStoredPaths.moved(action.getBuildFilePath(), move.oldPath(), move.newPath()));
    }
    // Consulo: TODO the build file of a Haxe test run configuration (HaxeTestRunConfiguration)
    // follows too - v2/testing/run is not ported yet
    // Consulo: the run manager hands out copies of the tasks - a changed list is set back
    List<BeforeRunTask> tasks = runManager.getBeforeRunTasks(configuration);
    List<BeforeRunTask> followed = new ArrayList<>(tasks.size());
    boolean changed = false;
    for (BeforeRunTask task : tasks) {
      if (task instanceof HaxeActionBeforeRunTaskProvider.Task step) {
        String moved = HaxeStoredPaths.moved(step.getBuildFilePath(), move.oldPath(), move.newPath());
        if (!moved.equals(step.getBuildFilePath())) {
          step.setBuildFilePath(moved);
          changed = true;
        }
      }
      followed.add(task);
    }
    if (changed) {
      runManager.setBeforeRunTasks(configuration, followed, false);
    }
  }
}
