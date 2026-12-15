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
package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.runner.debugger.HaxeVariableSourceNavigator;
import com.intellij.plugins.haxe.util.HaxeQnameResolveUtil;
import consulo.application.ReadAction;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerUtil;
import consulo.execution.debug.XSourcePosition;
import consulo.execution.debug.frame.XNavigatable;
import consulo.execution.debugger.dap.protocol.DAP;
import consulo.execution.debugger.dap.protocol.Variable;
import consulo.execution.debugger.dap.value.DAPValuePresentation;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The Variables view of a Haxe debug session: Jump to Source resolves the
 * variable's access path ({@code evaluateName}) through the Haxe resolver,
 * Jump to Type Source finds the reported runtime type in the class index —
 * both falling back to the adapter's own declaration locations.
 * <p>
 * Consulo: upstream's own value tree ({@code HaxeDebuggerValue}/{@code DapValue})
 * is replaced by consulo-dap's values; its navigation lives here.
 */
public class HaxeDapValuePresentation implements DAPValuePresentation {
  private final XDebugSession mySession;

  public HaxeDapValuePresentation(XDebugSession session) {
    mySession = session;
  }

  @Override
  public boolean canNavigateToSource(Variable variable) {
    return hasPath(variable) || DAPValuePresentation.super.canNavigateToSource(variable);
  }

  @Override
  public void computeSourcePosition(DAP dap, XNavigatable navigatable, Variable variable) {
    if (!hasPath(variable)) {
      DAPValuePresentation.super.computeSourcePosition(dap, navigatable, variable);
      return;
    }
    HaxeVariableSourceNavigator.navigate(mySession, variable.evaluateName, null, variable.name, navigatable);
  }

  @Override
  public boolean canNavigateToTypeSource(Variable variable) {
    return variable.type != null && !variable.type.isBlank();
  }

  @Override
  public void computeTypeSourcePosition(XNavigatable navigatable, Variable variable) {
    String typeName = variable.type;
    ReadAction.nonBlocking(() -> typePosition(typeName))
      .expireWhen(() -> mySession.getProject().isDisposed() || mySession.isStopped())
      .submit(AppExecutorUtil.getAppExecutorService())
      .onSuccess(navigatable::setSourcePosition)
      .onError(error -> navigatable.setSourcePosition(null));
  }

  private @Nullable XSourcePosition typePosition(@Nullable String typeName) {
    if (typeName == null || typeName.isBlank()) {
      return null;
    }
    List<HaxeClass> candidates = HaxeQnameResolveUtil.findRuntimeTypes(typeName.trim(), mySession.getProject());
    return candidates.isEmpty() ? null : XDebuggerUtil.getInstance().createPositionByElement(candidates.getFirst().getNavigationElement());
  }

  private static boolean hasPath(Variable variable) {
    return variable.evaluateName != null && !variable.evaluateName.isBlank();
  }
}
