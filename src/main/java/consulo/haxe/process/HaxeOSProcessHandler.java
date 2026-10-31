/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package consulo.haxe.process;

import consulo.process.BaseProcessHandler;
import consulo.process.ExecutionException;
import consulo.process.ProcessOutputTypes;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.io.BaseOutputReader;
import consulo.process.io.ProcessIOExecutorService;
import consulo.util.dataholder.Key;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.concurrent.Future;

/**
 * A process handler over a plain {@link Process}, for the callers that need the
 * Process itself (its stderr for a stdio display channel, its process tree on
 * cancel) - the platform's OS process handler is internal.
 */
public class HaxeOSProcessHandler extends BaseProcessHandler {
  private final Process myProcess;
  private final @Nullable String myCommandLine;
  private final Charset myCharset;
  private final BaseOutputReader.Options myReaderOptions;
  private final boolean myReadErrorStream;

  public HaxeOSProcessHandler(Process process, @Nullable String commandLine, @Nullable Charset charset) {
    this(process, commandLine, charset, BaseOutputReader.Options.NON_BLOCKING, true);
  }

  /**
   * @param readErrorStream false leaves stderr unread, for a caller that reads it itself
   */
  public HaxeOSProcessHandler(Process process,
                              @Nullable String commandLine,
                              @Nullable Charset charset,
                              BaseOutputReader.Options readerOptions,
                              boolean readErrorStream) {
    myProcess = process;
    myCommandLine = commandLine;
    myCharset = charset == null ? Charset.defaultCharset() : charset;
    myReaderOptions = readerOptions;
    myReadErrorStream = readErrorStream;
  }

  public static HaxeOSProcessHandler start(GeneralCommandLine commandLine,
                                           BaseOutputReader.Options readerOptions,
                                           boolean readErrorStream) throws ExecutionException {
    Process process = commandLine.createProcess();
    return new HaxeOSProcessHandler(process, commandLine.getCommandLineString(), commandLine.getCharset(), readerOptions,
                                    readErrorStream);
  }

  public Process getProcess() {
    return myProcess;
  }

  @Override
  public void startNotify() {
    if (myCommandLine != null) {
      notifyTextAvailable(myCommandLine + '\n', ProcessOutputTypes.SYSTEM);
    }
    super.startNotify();

    Reader stdout = new Reader(myProcess.getInputStream(), ProcessOutputTypes.STDOUT, "output stream of " + myCommandLine);
    Reader stderr = myReadErrorStream
                    ? new Reader(myProcess.getErrorStream(), ProcessOutputTypes.STDERR, "error stream of " + myCommandLine)
                    : null;
    ProcessIOExecutorService.INSTANCE.execute(() -> {
      int exitCode;
      try {
        exitCode = myProcess.waitFor();
      }
      catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
      }
      // tell the readers no more output will come, and let them flush what they hold
      if (stderr != null) {
        stderr.stop();
      }
      stdout.stop();
      try {
        if (stderr != null) {
          stderr.waitFor();
        }
        stdout.waitFor();
      }
      catch (InterruptedException ignore) {
      }
      notifyProcessTerminated(exitCode);
    });
  }

  @Override
  protected void destroyProcessImpl() {
    myProcess.descendants().forEach(ProcessHandle::destroy);
    myProcess.destroy();
  }

  @Override
  protected void detachProcessImpl() {
    notifyProcessDetached();
  }

  @Override
  public boolean detachIsDefault() {
    return false;
  }

  @Override
  public @Nullable OutputStream getProcessInput() {
    return myProcess.getOutputStream();
  }

  private final class Reader extends BaseOutputReader {
    private final Key<?> myOutputType;

    Reader(InputStream stream, Key<?> outputType, String presentableName) {
      super(new InputStreamReader(stream, myCharset), myReaderOptions);
      myOutputType = outputType;
      start(presentableName);
    }

    @Override
    protected Future<?> executeOnPooledThread(Runnable runnable) {
      return ProcessIOExecutorService.INSTANCE.submit(runnable);
    }

    @Override
    protected void onTextAvailable(String text) {
      notifyTextAvailable(text, myOutputType);
    }
  }
}
