package com.intellij.plugins.haxe.v2.buildtools;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.application.progress.ProgressIndicator;
import consulo.compiler.BeforeCompileTask;
import consulo.compiler.CompileContext;
import consulo.compiler.CompilerMessageCategory;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.RunContentDescriptor;
import consulo.execution.ui.RunContentManager;
import consulo.module.Module;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildChain.Outcome;
import icons.HaxeIcons;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Makes the IDE's Build Project / Build Module actions run the modules' build
 * commands (Compilation | Build command in the Haxe tool window, else the
 * module's default build file). Modules set to skip building, or without a
 * build file to default to, are left to the platform's default runner. Commands run
 * sequentially in one "Haxe Build" console, streaming while they run; the first
 * failure aborts the build, and so does the tab's Stop.
 * <p>
 * Consulo: the platform has no project task runners - the commands run as a task
 * before the make's compilers, which waits for the chain and fails the make when
 * a command fails (upstream: a ProjectTaskRunner answering a promise).
 */
@ExtensionImpl
public final class HaxeProjectTaskRunner implements BeforeCompileTask {

  private static final long POLL_MS = 100;

  /** The modules of the compile scope with a build command to run, in scope order. */
  private static List<String> buildableContainers(Project project, Module[] modules) {
    Set<String> containerIds = new LinkedHashSet<>();
    for (Module module : modules) {
      if (module.isDisposed()) continue;
      String containerId = module.getName();
      if (HaxeReadActions.compute(() -> HaxeCompileCommands.effectiveCommand(project, containerId)) != null) {
        containerIds.add(containerId);
      }
    }
    return List.copyOf(containerIds);
  }

  @Override
  public boolean execute(CompileContext context) {
    Project project = context.getProject();
    List<String> containerIds = buildableContainers(project, context.getCompileScope().getAffectedModules());
    if (containerIds.isEmpty()) return true;

    CompletableFuture<Outcome> promise = new CompletableFuture<>();
    HaxeBuildChain chain = new HaxeBuildChain(project, containerIds, promise);
    boolean[] started = {false};
    Application.get().invokeAndWait(() -> {
      if (project.isDisposed()) return;
      // the build commands come from the project's configuration and the
      // compile runs macros - project code
      if (!HaxeProjectTrust.confirmForAction(project, HaxeBundle.message("haxe.trust.action.build"))) return;
      showBuildConsole(project, chain);
      chain.start();
      started[0] = true;
    });
    Outcome outcome = started[0] ? await(context.getProgressIndicator(), promise, chain) : Outcome.ABORTED;
    if (outcome == Outcome.SUCCESS) return true;
    context.newMessage(CompilerMessageCategory.ERROR, HaxeBundle.messageValue("haxe.build.make.failed", outcome.name().toLowerCase()))
      .add();
    return false;
  }

  /** Waits for the chain; a cancelled make ends the chain the way Stop does. */
  private static Outcome await(ProgressIndicator indicator, CompletableFuture<Outcome> promise, HaxeBuildChain chain) {
    while (true) {
      if (indicator.isCanceled()) {
        chain.destroyProcess();
      }
      try {
        return promise.get(POLL_MS, TimeUnit.MILLISECONDS);
      }
      catch (TimeoutException ignored) {
        // poll the cancellation again
      }
      catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        chain.destroyProcess();
        return Outcome.ABORTED;
      }
      catch (ExecutionException e) {
        return Outcome.FAILURE;
      }
    }
  }

  /** Opens the "Haxe Build" tab on the chain: its console streams the output, its Stop ends the chain. */
  private static void showBuildConsole(Project project, HaxeBuildChain chain) {
    ConsoleView console = TextConsoleBuilderFactory.getInstance()
      .createBuilder(project)
      .getConsole();
    console.attachToProcess(chain);
    String title = HaxeBundle.message("haxe.build.console.title");
    RunContentDescriptor descriptor = new RunContentDescriptor(console, chain, console.getComponent(), title, HaxeIcons.HAXE_LOGO);
    project.getInstance(RunContentManager.class)
      .showRunContent(DefaultRunExecutor.getRunExecutorInstance(), descriptor);
    chain.startNotify();
  }
}
