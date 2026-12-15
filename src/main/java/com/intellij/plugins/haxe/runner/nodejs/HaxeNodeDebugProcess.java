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
package com.intellij.plugins.haxe.runner.nodejs;

import com.github.kklisura.cdt.protocol.events.debugger.Paused;
import consulo.execution.ExecutionResult;
import consulo.execution.debug.XDebugSession;
import consulo.javascript.debugger.cdt.CDTProcessBase;
import consulo.process.ExecutionException;

/**
 * A node session of a Haxe program compiled to JavaScript: Chrome DevTools
 * protocol to node's inspector; breakpoints in Haxe sources bind through the
 * generated script's source map ({@code -debug} makes haxe write the
 * {@code .js.map}), see HaxeSourceMappedBreakpointTypeProvider.
 */
public class HaxeNodeDebugProcess extends CDTProcessBase {
  private boolean myFirstPause = true;

  public HaxeNodeDebugProcess(XDebugSession session, ExecutionResult result) throws ExecutionException {
    super(session, result);
  }

  @Override
  protected void onPause(Paused event) {
    // --inspect-brk holds the program at its first statement until the breakpoints are set
    if (myFirstPause) {
      myFirstPause = false;
      invoke(devTools -> devTools.getDebugger().resume());
      return;
    }
    super.onPause(event);
  }
}
