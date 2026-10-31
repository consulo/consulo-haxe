package com.intellij.plugins.haxe.v2.buildtools.server;

import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.internal.OSProcessHandler;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.process.ProcessOutputType;
import com.intellij.openapi.util.Key;
import consulo.process.io.BaseOutputReader;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.OutputStream;

import java.util.function.IntFunction;
import java.util.function.ObjIntConsumer;

/**
 * One haxe server process as every manager runs it: its console output, its
 * process handler and the start/stop/termination mechanics. {@code id}
 * identifies it across managers; {@code port} is the port it serves on or
 * connected through, for a stdio display process an id above every port, -1
 * while it does not run.
 */
class HaxeServerProcess {

  final String id;
  final String executablePath;
  /** The SDK the process serves, null for the project default; its folders lead the process's PATH. */
  @Nullable final String sdkName;
  final String displayName;
  final HaxeServerConsoleOutput output = new HaxeServerConsoleOutput();
  private volatile OSProcessHandler handler;
  int port = -1;

  HaxeServerProcess(String id, String executablePath, @Nullable String sdkName, String displayName) {
    this.id = id;
    this.executablePath = executablePath;
    this.sdkName = sdkName;
    this.displayName = displayName;
  }

  boolean isAlive() {
    OSProcessHandler current = handler;
    return current != null && !current.isProcessTerminated();
  }

  /** The handler of the running process; null after a stop. A termination callback compares its handler with this one. */
  @Nullable
  OSProcessHandler handler() {
    return handler;
  }

  /**
   * Starts the command. Its output goes to the console, the command line as
   * the first line; {@code onTerminated} gets the handler and the exit code
   * when the process ends, whether it died or was stopped. A {@code stdio}
   * server keeps its stdin and stderr for the frames of its requests and
   * answers, so the console shows its stdout alone.
   */
  void start(GeneralCommandLine commandLine,
             boolean stdio,
             IntFunction<String> terminatedMessage,
             ObjIntConsumer<OSProcessHandler> onTerminated) throws ExecutionException {
    OSProcessHandler started = newHandler(commandLine, stdio);
    started.addProcessListener(new Forwarder(started, terminatedMessage, onTerminated));
    // assigned before the start, so a process that dies at once still matches its handler
    handler = started;
    started.startNotify();
    if (!stdio) closeInput(started);
  }

  /**
   * Closes the stdin of a socket server, which reads none: haxe 3 reads its own
   * stdin for a {@code -D display-stdin} request that carries no buffer, and
   * an open pipe nobody writes would hang that request.
   */
  private static void closeInput(OSProcessHandler started) {
    OutputStream input = started.getProcessInput();
    if (input == null) return;
    try {
      input.close();
    } catch (IOException ignored) {
      // a process that already exited has nothing left to read
    }
  }

  /** Stops the process. The handler is cleared first, so the termination callback recognizes a deliberate stop. */
  void stop() {
    OSProcessHandler current = handler;
    handler = null;
    port = -1;
    if (current != null && !current.isProcessTerminated()) {
      current.destroyProcess();
    }
  }

  private static OSProcessHandler newHandler(GeneralCommandLine commandLine, boolean stdio) throws ExecutionException {
    return new OSProcessHandler(commandLine) {
      // a server is a long-running, mostly idle daemon, and the default reader busy-polls and wastes CPU
      @Override
      protected BaseOutputReader.Options readerOptions() {
        return BaseOutputReader.Options.forMostlySilentProcess();
      }

      // a stdio server answers on stderr, which its display channel reads instead of the console
      @Override
      protected boolean processHasSeparateErrorStream() {
        return !stdio;
      }
    };
  }

  /** Forwards the process output to the console and reports the end of the process. */
  private final class Forwarder implements ProcessListener {
    private final OSProcessHandler started;
    private final IntFunction<String> terminatedMessage;
    private final ObjIntConsumer<OSProcessHandler> onTerminated;

    Forwarder(OSProcessHandler started,
              IntFunction<String> terminatedMessage,
              ObjIntConsumer<OSProcessHandler> onTerminated) {
      this.started = started;
      this.terminatedMessage = terminatedMessage;
      this.onTerminated = onTerminated;
    }

    @Override
    public void onTextAvailable(ProcessEvent event, Key outputType) {
      output.broadcast(event.getText(), outputType);
    }

    @Override
    public void processTerminated(ProcessEvent event) {
      output.broadcast(terminatedMessage.apply(event.getExitCode()) + "\n", ProcessOutputType.SYSTEM);
      onTerminated.accept(started, event.getExitCode());
    }
  }
}
