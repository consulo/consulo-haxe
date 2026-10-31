/*
 * Copyright 2017 Eric Bishton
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
package com.intellij.plugins.haxe.compilation;

import com.intellij.plugins.haxe.util.CompilationContext;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;

/**
 * Runs the compiler and handles its output.
 *
 * Consulo: a plain output pump over the Process rather than an OS process handler (that
 * one is platform-internal); the caller needs the Process itself to stop the whole tree on
 * cancel (see HaxeProcessTreeUtil).
 *
 * Created by ebishton on 6/14/17.
 */
public class HaxeCompilerProcessHandler {

  static final String STDERR_PREFIX = "(stderr) ";

  final CompilationContext context;
  private final Process process;
  private final String commandLine;
  private final Charset charset;
  private @Nullable Thread stdoutReader;
  private @Nullable Thread stderrReader;

  public HaxeCompilerProcessHandler(CompilationContext context,
                                    Process process,
                                    /**/ String commandLine,
                                    @Nullable Charset charset) {
    this.context = context;
    this.process = process;
    this.commandLine = commandLine;
    this.charset = charset == null ? Charset.defaultCharset() : charset;
  }

  public Process getProcess() {
    return process;
  }

  public void startNotify() {
    stdoutReader = startReader(process.getInputStream(), "", "output stream of " + commandLine);
    stderrReader = startReader(process.getErrorStream(), STDERR_PREFIX, "error stream of " + commandLine);
  }

  /** True once the process ended and all its output was handled. */
  public boolean waitFor(long timeoutMillis) {
    try {
      if (!process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) return false;
      if (stdoutReader != null) stdoutReader.join();
      if (stderrReader != null) stderrReader.join();
      return true;
    }
    catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  public int getExitCode() {
    int exitCode = process.exitValue();
    if (exitCode != 0) {
      context.handleOutput(new String[]{"Command exited with an error code : " + exitCode});
    }
    return exitCode;
  }

  private Thread startReader(InputStream stream, String prefix, String name) {
    Thread thread = new Thread(() -> {
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, charset))) {
        String line;
        while ((line = reader.readLine()) != null) {
          if (!line.trim().isEmpty()) {// avoid empty lines
            notifyTextAvailable(prefix + line);
          }
        }
      }
      catch (IOException ignored) {
        // the stream closes when the process is destroyed
      }
    }, name);
    thread.setDaemon(true);
    thread.start();
    return thread;
  }

  private synchronized void notifyTextAvailable(String text) {
    context.handleOutput(new String[]{text});
    // TODO mlo: add support for compiler new output format
  }
}
