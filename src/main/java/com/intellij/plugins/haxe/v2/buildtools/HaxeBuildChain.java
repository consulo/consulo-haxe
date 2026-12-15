package com.intellij.plugins.haxe.v2.buildtools;

import consulo.process.BaseProcessHandler;
import consulo.process.ExecutionException;
import consulo.process.KillableProcessHandler;
import consulo.process.ProcessHandlerBuilder;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.process.ProcessOutputType;
import consulo.process.ProcessOutputTypes;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import consulo.application.util.concurrent.AppExecutorUtil;
import org.jspecify.annotations.Nullable;

import java.io.OutputStream;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The process behind the Build Project console: the containers' build commands
 * run one after another, each as its own killable colored process handler
 * whose output is forwarded here, so a console attached to this handler streams
 * every command while it runs. The first non-zero exit ends the chain; Stop
 * kills the running command and ends it too. The task's future completes once,
 * when the chain ends.
 * <p>
 * Consulo: ProcessHandler is an interface - the base class is BaseProcessHandler;
 * the commands start through ProcessHandlerBuilder, and the outcome is our own
 * {@link Outcome} (upstream: IntelliJ's ProjectTaskRunner.Result in an AsyncPromise).
 */
final class HaxeBuildChain extends BaseProcessHandler {

  /** How a build ended. */
  enum Outcome {
    SUCCESS, FAILURE, ABORTED
  }

  private static final int NO_COMMAND_EXIT_CODE = -1;

  private final Project project;
  private final Iterator<String> containerIds;
  private final CompletableFuture<Outcome> promise;
  private final Object lock = new Object();
  // both guarded by lock
  private @Nullable KillableProcessHandler current;
  private boolean stopped;

  HaxeBuildChain(Project project, List<String> containerIds, CompletableFuture<Outcome> promise) {
    this.project = project;
    this.containerIds = containerIds.iterator();
    this.promise = promise;
  }

  /** Starts the chain; call after {@link #startNotify()}, from any thread. */
  void start() {
    AppExecutorUtil.getAppExecutorService().execute(() -> {
      HaxeUnsavedDocuments.saveAll();
      buildNext();
    });
  }

  /** Pooled thread: launches the next container's command, or ends the chain. */
  private void buildNext() {
    if (isStopped() || project.isDisposed()) {
      finish(Outcome.ABORTED, NO_COMMAND_EXIT_CODE);
      return;
    }
    if (!containerIds.hasNext()) {
      printSystem(HaxeBundle.message("haxe.build.console.done"));
      finish(Outcome.SUCCESS, 0);
      return;
    }
    String containerId = containerIds.next();
    HaxeCompileCommands.Resolved resolved = HaxeReadActions.compute(() -> HaxeCompileCommands.resolve(project, containerId));
    if (resolved == null) {
      // the task saw a command, but it may have gone stale since - not an error
      buildNext();
      return;
    }
    List<String> command = HaxeCompileCommands.connectIfEnabled(project, containerId, resolved.connectEligible(), resolved.command());
    printSystem("[" + containerId + "] " + String.join(" ", command));
    startCommand(containerId, command, resolved.workDirectory());
  }

  private void startCommand(String containerId, List<String> command, @Nullable String workDirectory) {
    KillableProcessHandler handler;
    try {
      GeneralCommandLine commandLine = HaxeToolCommandLines.interactive(project, containerId, command, workDirectory);
      handler = (KillableProcessHandler)ProcessHandlerBuilder.create(commandLine).colored().killable().build();
    }
    catch (ExecutionException e) {
      printSystem(HaxeBundle.message("haxe.build.console.start.failed", containerId, e.getMessage()));
      finish(Outcome.FAILURE, NO_COMMAND_EXIT_CODE);
      return;
    }
    handler.addProcessListener(forwardingListener(containerId));
    synchronized (lock) {
      current = handler;
    }
    handler.startNotify();
    // Stop pressed while the command was being launched
    if (isStopped()) handler.killProcess();
  }

  private ProcessListener forwardingListener(String containerId) {
    return new ProcessListener() {
      @Override
      public void onTextAvailable(ProcessEvent event, Key outputType) {
        // the handler's only system-typed output is its own command-line echo
        // on startNotify; the container-prefixed line above replaces it
        if (ProcessOutputType.SYSTEM.equals(outputType)) return;
        notifyTextAvailable(event.getText(), outputType);
      }

      @Override
      public void processTerminated(ProcessEvent event) {
        onCommandExit(containerId, event.getExitCode());
      }
    };
  }

  private void onCommandExit(String containerId, int exitCode) {
    boolean wasStopped;
    synchronized (lock) {
      current = null;
      wasStopped = stopped;
    }
    if (wasStopped) {
      printSystem(HaxeBundle.message("haxe.build.console.stopped"));
      finish(Outcome.ABORTED, exitCode);
    }
    else if (exitCode != 0) {
      printSystem(HaxeBundle.message("haxe.build.console.failed", containerId, exitCode));
      finish(Outcome.FAILURE, exitCode);
    }
    else {
      AppExecutorUtil.getAppExecutorService().execute(this::buildNext);
    }
  }

  private void finish(Outcome result, int exitCode) {
    notifyProcessTerminated(exitCode);
    promise.complete(result);
  }

  private void printSystem(String line) {
    notifyTextAvailable(line + "\n", ProcessOutputTypes.SYSTEM);
  }

  private boolean isStopped() {
    synchronized (lock) {
      return stopped;
    }
  }

  /** Marks the chain stopped and hands back the running command, if any. */
  @Nullable
  private KillableProcessHandler stop() {
    synchronized (lock) {
      stopped = true;
      return current;
    }
  }

  /** Stop in the console tab: the running command is killed outright and the chain ends after it. */
  @Override
  protected void destroyProcessImpl() {
    KillableProcessHandler running = stop();
    if (running != null) running.killProcess();
  }

  @Override
  protected void detachProcessImpl() {
    KillableProcessHandler running = stop();
    if (running != null) running.detachProcess();
    notifyProcessDetached();
    promise.complete(Outcome.ABORTED);
  }

  @Override
  public boolean detachIsDefault() {
    return false;
  }

  /** Console input reaches whichever command is running, so a tool's prompt can be answered. */
  @Override
  public OutputStream getProcessInput() {
    return new HaxeForwardingProcessInput(this::runningInput);
  }

  @Nullable
  private OutputStream runningInput() {
    synchronized (lock) {
      return current == null ? null : current.getProcessInput();
    }
  }
}
