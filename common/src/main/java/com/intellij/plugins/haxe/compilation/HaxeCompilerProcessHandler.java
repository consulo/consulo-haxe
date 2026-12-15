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
import consulo.process.ProcessOutputTypes;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.util.dataholder.Key;

/**
 * Handles the compiler's output.
 *
 * Consulo: a listener on the platform process handler (built by the process handler factory)
 * rather than a process handler subclass; the name stays for upstream merges.
 *
 * Created by ebishton on 6/14/17.
 */
public class HaxeCompilerProcessHandler implements ProcessListener {

  static final String STDERR_PREFIX = "(stderr) ";

  final CompilationContext context;

  public HaxeCompilerProcessHandler(CompilationContext context) {
    this.context = context;
  }

  @Override
  public void processTerminated(ProcessEvent event) {
    int exitCode = event.getExitCode();
    if (exitCode != 0) {
      context.handleOutput(new String[]{"Command exited with an error code : " + exitCode});
    }
  }

  @Override
  public void onTextAvailable(ProcessEvent event, Key outputType) {
    if (ProcessOutputTypes.SYSTEM.equals(outputType)) return;
    String text = event.getText();
    if(text.trim().length()>0) {// avoid empty lines
      context.handleOutput(new String[]{ProcessOutputTypes.STDERR.equals(outputType) ? STDERR_PREFIX + text : text});
    }
    // TODO mlo: add support for compiler new output format
  }
}
