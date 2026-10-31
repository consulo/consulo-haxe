package com.intellij.plugins.haxe.v2.buildtools;

import consulo.execution.executor.DefaultRunExecutor;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.RunContentDescriptor;
import consulo.execution.ui.RunContentManager;
import consulo.application.ApplicationManager;
import consulo.module.Module;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.task.ModuleBuildTask;
import com.intellij.task.ProjectTask;
import com.intellij.task.ProjectTaskContext;
import com.intellij.task.ProjectTaskRunner;
import com.intellij.task.TaskRunnerResults;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;
import org.jetbrains.concurrency.AsyncPromise;
import org.jetbrains.concurrency.Promise;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import consulo.util.concurrent.AsyncPromise;
import consulo.util.concurrent.Promise;

/**
 * Makes the IDE's Build Project / Build Module actions run the modules' build
 * commands (Compilation | Build command in the Haxe tool window, else the
 * module's default build file). Modules set to skip building, or without a
 * build file to default to, are left to the platform's default runner. Commands run
 * sequentially in one "Haxe Build" console, streaming while they run; the first
 * failure aborts the build, and so does the tab's Stop.
 */
public final class HaxeProjectTaskRunner extends ProjectTaskRunner {

  @Override
  public boolean canRun(Project project, ProjectTask projectTask, @Nullable ProjectTaskContext context) {
    if (!(projectTask instanceof ModuleBuildTask moduleTask)) return false;
    Module module = moduleTask.getModule();
    if (module.isDisposed()) return false;
    String containerId = module.getName();
    return HaxeReadActions.compute(() -> HaxeCompileCommands.effectiveCommand(project, containerId)) != null;
  }

  @Override
  public Promise<Result> run(Project project,
                                      ProjectTaskContext context,
                                      ProjectTask ... tasks) {
    AsyncPromise<Result> promise = new AsyncPromise<>();

    Set<String> containerIds = new LinkedHashSet<>();
    for (ProjectTask task : tasks) {
      if (task instanceof ModuleBuildTask moduleTask) {
        containerIds.add(moduleTask.getModule().getName());
      }
    }
    if (containerIds.isEmpty()) {
      promise.setResult(TaskRunnerResults.SUCCESS);
      return promise;
    }

    ApplicationManager.getApplication().invokeLater(() -> {
      if (project.isDisposed()) {
        promise.setResult(TaskRunnerResults.ABORTED);
        return;
      }
      // the build commands come from the project's configuration and the
      // compile runs macros - project code
      if (!HaxeProjectTrust.confirmForAction(project, HaxeBundle.message("haxe.trust.action.build"))) {
        promise.setResult(TaskRunnerResults.ABORTED);
        return;
      }
      HaxeBuildChain chain = new HaxeBuildChain(project, List.copyOf(containerIds), promise);
      showBuildConsole(project, chain);
      // a task promise cancelled from outside ends the chain the way Stop does
      promise.onError(error -> chain.destroyProcess());
      chain.start();
    });
    return promise;
  }

  /** Opens the "Haxe Build" tab on the chain: its console streams the output, its Stop ends the chain. */
  private static void showBuildConsole(Project project, HaxeBuildChain chain) {
    ConsoleView console = TextConsoleBuilderFactory.getInstance()
      .createBuilder(project)
      .getConsole();
    console.attachToProcess(chain);
    String title = HaxeBundle.message("haxe.build.console.title");
    RunContentDescriptor descriptor = new RunContentDescriptor(console, chain, console.getComponent(), title, HaxeIcons.HAXE_LOGO);
    RunContentManager.getInstance(project)
      .showRunContent(DefaultRunExecutor.getRunExecutorInstance(), descriptor);
    chain.startNotify();
  }
}
