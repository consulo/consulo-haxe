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

import com.intellij.plugins.haxe.runner.debugger.HaxeBreakpointType;
import com.intellij.plugins.haxe.runner.debugger.HaxeDebuggerEditorsProvider;
import com.intellij.plugins.haxe.runner.debugger.HaxeDebuggerSettings;
import com.intellij.plugins.haxe.runner.debugger.HaxeExpressionPointHighlighter;
import com.intellij.plugins.haxe.runner.debugger.HaxeExpressionSteppingToggleAction;
import com.intellij.plugins.haxe.runner.debugger.HaxeToStringRenderToggleAction;
import com.intellij.plugins.haxe.runner.debugger.exceptions.HaxeExceptionBreakpointProperties;
import com.intellij.plugins.haxe.runner.debugger.exceptions.HaxeExceptionBreakpointType;
import com.intellij.plugins.haxe.runner.debugger.dap.HaxeSourceMappingDAP;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerUtil;
import consulo.execution.debug.XSourcePosition;
import consulo.execution.debug.breakpoint.XExpression;
import consulo.execution.debug.breakpoint.XLineBreakpoint;
import consulo.execution.debug.event.XDebugSessionListener;
import consulo.execution.debug.breakpoint.XBreakpoint;
import consulo.execution.debug.breakpoint.XBreakpointHandler;
import consulo.execution.debug.breakpoint.XLineBreakpointType;
import consulo.execution.debug.evaluation.XDebuggerEditorsProvider;
import consulo.execution.debug.frame.XExecutionStack;
import consulo.execution.debug.frame.XStackFrame;
import consulo.execution.debug.frame.XSuspendContext;
import consulo.execution.debug.step.HasSmartStepInto;
import consulo.execution.debug.step.XSmartStepIntoHandler;
import consulo.execution.debugger.dap.DAPDebugProcess;
import consulo.execution.debugger.dap.DAPStackFrame;
import consulo.execution.debugger.dap.protocol.StackFrame;
import consulo.execution.debugger.dap.protocol.StepInArguments;
import consulo.execution.debugger.dap.value.DAPValuePresentation;
import consulo.logging.Logger;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The Haxe side shared by every consulo-dap based Haxe debugger: Haxe line
 * breakpoints and editors, the Haxe exception breakpoints mapped onto the
 * adapter's {@code setExceptionBreakpoints} filters, smart step into, the
 * toString rendering and expression stepping toggles and the Haxe-aware
 * variable navigation.
 * <p>
 * Consulo: replaces upstream's own DAP client ({@code DapDebugProcess} with
 * its {@code DapBackend} strategies); each feature a backend declared with a
 * capability flag is an overridable method here, and the custom requests go
 * through consulo-dap's generic {@code request}.
 */
public abstract class HaxeDapDebugProcess extends DAPDebugProcess implements HasSmartStepInto {
  private static final Logger LOG = Logger.getInstance(HaxeDapDebugProcess.class);
  private static final long STEP_IN_TARGETS_TIMEOUT_SECONDS = 15;

  private final XDebuggerEditorsProvider myEditorsProvider = new HaxeDebuggerEditorsProvider();
  private final @Nullable XSmartStepIntoHandler<?> mySmartStepIntoHandler;
  private volatile boolean myExpressionStepping;
  private volatile @Nullable HaxeExpressionPointHighlighter myExpressionHighlighter;
  private XBreakpointHandler<?> @Nullable [] myBreakpointHandlers;

  protected HaxeDapDebugProcess(XDebugSession session) {
    super(session);
    mySmartStepIntoHandler = createSmartStepIntoHandler();
    if (supportsExpressionStepping()) {
      HaxeExpressionPointHighlighter highlighter = new HaxeExpressionPointHighlighter(session.getProject());
      myExpressionHighlighter = highlighter;
      session.addSessionListener(new XDebugSessionListener() {
        @Override
        public void sessionPaused() {
          showExpressionPoint();
        }

        @Override
        public void stackFrameChanged() {
          showExpressionPoint();
        }

        @Override
        public void sessionResumed() {
          highlighter.clear();
        }

        @Override
        public void sessionStopped() {
          highlighter.clear();
        }
      });
    }
  }

  // --- capabilities (upstream's DapBackend flags) ---

  /** Whether the adapter understands the Haxe exception filters of {@code setExceptionBreakpoints}. */
  protected boolean supportsExceptionFilters() {
    return false;
  }

  /** The adapter's id for "stop on every throw, caught or not". */
  protected String anyThrowFilterId() {
    return "thrown";
  }

  /** The adapter's id for "stop when no catch will handle the throw". */
  protected String uncaughtFilterId() {
    return "uncaught";
  }

  /** The adapter's id for "stop on runtime critical errors" (null access, ...). */
  protected String criticalFilterId() {
    return "critical";
  }

  /** Whether the adapter understands the custom {@code custom/setToStringRendering} request. */
  protected boolean supportsToStringRendering() {
    return false;
  }

  /** Whether the adapter understands the custom {@code custom/setExpressionStepping} request (eval only). */
  protected boolean supportsExpressionStepping() {
    return false;
  }

  /**
   * The smart step into handler: {@link AdapterTargetsSmartStepHandler} for
   * adapters answering DAP {@code stepInTargets}, {@link PsiResolvedSmartStepHandler}
   * for the Haxe servers' {@code custom/stepIntoFunction}; null for none.
   */
  protected @Nullable XSmartStepIntoHandler<?> createSmartStepIntoHandler() {
    return null;
  }

  /**
   * Rewrites an evaluated expression or a breakpoint condition before it is
   * sent (e.g. qualifying bare class names against the source file's
   * imports); called on a pooled thread through {@link #requestHooks()}. The
   * default sends expressions as written.
   */
  protected String qualifyExpression(@Nullable XSourcePosition position, String expression) {
    return expression;
  }

  /**
   * Why the adapter cannot take {@code condition} on a breakpoint, or null
   * when it can. A rejected breakpoint is withheld from the adapter and shown
   * invalid with the reason - arming it without the condition would make it
   * stop every time.
   */
  protected @Nullable String conditionProblem(String condition) {
    return null;
  }

  /**
   * Consulo: upstream's evaluator and breakpoint manager asked the backend to
   * qualify; consulo-dap sends evaluate and setBreakpoints itself, so a
   * subclass that qualifies hands these hooks to its {@link HaxeSourceMappingDAP}.
   */
  protected HaxeSourceMappingDAP.RequestHooks requestHooks() {
    return new HaxeSourceMappingDAP.RequestHooks() {
      @Override
      public String evaluatedExpression(String expression, @Nullable Integer frameId) {
        return qualifyExpression(framePosition(frameId), expression);
      }

      @Override
      public String breakpointCondition(String condition, String sourcePath, int dapLine) {
        VirtualFile file = findSourceFile(sourcePath);
        XSourcePosition position = XDebuggerUtil.getInstance().createPosition(file, createContext().lineMapper().fromDAP(dapLine));
        return qualifyExpression(position, condition);
      }
    };
  }

  /** The source position of the frame an evaluate runs in: the selected frame when it is that one, else the current position. */
  private @Nullable XSourcePosition framePosition(@Nullable Integer frameId) {
    XStackFrame current = getSession().getCurrentStackFrame();
    if (current instanceof DAPStackFrame frame && frameId != null && frame.getFrameId() == frameId) {
      return frame.getSourcePosition();
    }
    return getSession().getCurrentPosition();
  }

  @Override
  protected CompletableFuture<?> registerBreakpoints(String filePath, Collection<? extends XLineBreakpoint<?>> breakpoints) {
    List<XLineBreakpoint<?>> accepted = new ArrayList<>(breakpoints.size());
    for (XLineBreakpoint<?> breakpoint : breakpoints) {
      XExpression condition = breakpoint.getConditionExpression();
      String problem = condition == null || condition.getExpression().isBlank() ? null : conditionProblem(condition.getExpression());
      if (problem == null) {
        accepted.add(breakpoint);
      }
      else {
        // withheld: without its condition the breakpoint would stop every time
        XDebugSession session = getSession();
        session.getProject().getUIAccess().give(() -> session.setBreakpointInvalid(breakpoint, problem));
      }
    }
    return super.registerBreakpoints(filePath, accepted);
  }

  // --- the shared Haxe pieces ---

  @Override
  protected XLineBreakpointType<?> getLineBreakpointType() {
    return HaxeBreakpointType.getInstance();
  }

  @Override
  public XDebuggerEditorsProvider getEditorsProvider() {
    return myEditorsProvider;
  }

  @Override
  protected DAPValuePresentation createPresentation() {
    return new HaxeDapValuePresentation(getSession());
  }

  @Override
  public @Nullable XSmartStepIntoHandler<?> getSmartStepIntoHandler() {
    return mySmartStepIntoHandler;
  }

  @Override
  public synchronized XBreakpointHandler<?>[] getBreakpointHandlers() {
    XBreakpointHandler<?>[] cached = myBreakpointHandlers;
    if (cached == null) {
      cached = createBreakpointHandlers();
      myBreakpointHandlers = cached;
    }
    return cached;
  }

  private XBreakpointHandler<?>[] createBreakpointHandlers() {
    XBreakpointHandler<?>[] handlers = super.getBreakpointHandlers();
    if (!supportsExceptionFilters()) {
      return handlers;
    }
    XBreakpointHandler<?>[] all = Arrays.copyOf(handlers, handlers.length + 1);
    all[handlers.length] = new XBreakpointHandler<XBreakpoint<HaxeExceptionBreakpointProperties>>(HaxeExceptionBreakpointType.class) {
      // the single shared Haxe exception category: any change (a toggle, a
      // Notifications checkbox, a per-class add) recomputes the filters
      @Override
      public void registerBreakpoint(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint) {
        updateExceptionFilters();
      }

      @Override
      public void unregisterBreakpoint(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint, boolean temporary) {
        updateExceptionFilters();
      }
    };
    return all;
  }

  /** Exception filters and settings go in-phase, before the platform's configurationDone. */
  @Override
  protected void onInitialized() {
    // a breakpoint already enabled from a previous IDE run arms here: the
    // registerBreakpoint callbacks alone would race startup
    if (supportsExceptionFilters()) {
      sendExceptionFilters();
    }
    // only a non-default needs announcing (the server starts with it off)
    if (supportsToStringRendering() && HaxeDebuggerSettings.getInstance(getSession().getProject()).isRenderObjectsWithToString()) {
      sendCustom("custom/setToStringRendering", new EnabledArguments(true));
    }
    super.onInitialized();
  }

  private void updateExceptionFilters() {
    if (getSession().isStopped()) {
      return;
    }
    getExecutor().execute(this::sendExceptionFilters);
  }

  private void sendExceptionFilters() {
    HaxeExceptionBreakpointType.ExceptionFilters filters = HaxeExceptionBreakpointType.buildFilters(
      getSession().getProject(), anyThrowFilterId(), uncaughtFilterId(), criticalFilterId());
    sendCustom("setExceptionBreakpoints", filters);
  }

  /** Sends a request whose answer carries nothing the IDE uses; failures are logged. */
  protected CompletableFuture<Object> sendCustom(String command, Object arguments) {
    return getDAP().request(command, arguments, Object.class).whenComplete((result, error) -> {
      if (error != null) {
        LOG.warn(command + " failed: " + errorMessage(error));
      }
    });
  }

  @Override
  public void registerAdditionalActions(DefaultActionGroup leftToolbar, DefaultActionGroup topToolbar, DefaultActionGroup settings) {
    super.registerAdditionalActions(leftToolbar, topToolbar, settings);
    if (supportsToStringRendering()) {
      settings.add(new HaxeToStringRenderToggleAction(getSession(), this::pushToStringRendering));
    }
    if (supportsExpressionStepping()) {
      settings.add(new HaxeExpressionSteppingToggleAction(() -> myExpressionStepping, this::pushExpressionStepping));
    }
  }

  /**
   * Live toggle: tell the server, then rebuild the views so the current
   * stop's variables re-render with the new labels. The settings page pushes
   * to every running session; an adapter that cannot honor it is a no-op.
   */
  public void pushToStringRendering(boolean enabled) {
    if (!supportsToStringRendering()) {
      return;
    }
    sendCustom("custom/setToStringRendering", new EnabledArguments(enabled))
      .whenComplete((result, error) -> getSession().rebuildViews());
  }

  // Consulo: upstream re-reports the current stop so the frames carry (or
  // drop) the expression spans at once; here the next stop shows the change
  private void pushExpressionStepping(boolean enabled) {
    myExpressionStepping = enabled;
    HaxeExpressionPointHighlighter highlighter = myExpressionHighlighter;
    if (!enabled && highlighter != null) {
      highlighter.clear();
    }
    sendCustom("custom/setExpressionStepping", new EnabledArguments(enabled));
  }

  private void showExpressionPoint() {
    HaxeExpressionPointHighlighter highlighter = myExpressionHighlighter;
    if (highlighter == null) {
      return;
    }
    XStackFrame frame = getSession().getCurrentStackFrame();
    if (!myExpressionStepping || !(frame instanceof DAPStackFrame dapFrame)) {
      highlighter.clear();
      return;
    }
    StackFrame stackFrame = dapFrame.getStackFrame();
    String path = stackFrame.source != null ? stackFrame.source.path : null;
    highlighter.show(path, stackFrame.line, stackFrame.column, stackFrame.endLine, stackFrame.endColumn);
  }

  // --- smart step into ---

  /** The thread and top frame of the current stop; null while running. */
  @Nullable StoppedFrame stoppedFrame() {
    XSuspendContext context = getSession().getSuspendContext();
    if (context == null) {
      return null;
    }
    XExecutionStack stack = context.getActiveExecutionStack();
    if (stack == null || !(stack.getTopFrame() instanceof DAPStackFrame top)) {
      return null;
    }
    return new StoppedFrame(activeThreadId(context), top.getFrameId());
  }

  record StoppedFrame(int threadId, int frameId) {
  }

  /**
   * The calls on the stopped line the user can step into (DAP
   * {@code stepInTargets}); empty when running or the adapter answers none.
   * Blocking: call off the EDT.
   */
  List<StepInTarget> requestStepInTargets() {
    StoppedFrame frame = stoppedFrame();
    if (frame == null) {
      return List.of();
    }
    try {
      StepInTargetsResult result = getDAP().request("stepInTargets", new StepInTargetsArguments(frame.frameId()), StepInTargetsResult.class)
        .get(STEP_IN_TARGETS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return result != null && result.targets != null ? List.of(result.targets) : List.of();
    }
    catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return List.of();
    }
    catch (Exception e) {
      LOG.warn("smart-step: stepInTargets failed for frame " + frame.frameId() + ": " + errorMessage(e));
      return List.of();
    }
  }

  /** Smart step into: enter the call chosen from the step-in targets. */
  void stepIntoTarget(int targetId) {
    StoppedFrame frame = stoppedFrame();
    if (frame == null) {
      return;
    }
    StepInArguments arguments = new StepInArguments(frame.threadId());
    arguments.targetId = targetId;
    getDAP().stepIn(arguments).whenComplete((result, error) -> {
      if (error != null) {
        getSession().reportError(errorMessage(error));
      }
    });
  }

  /**
   * Smart step into the chosen callee (custom {@code custom/stepIntoFunction}).
   * {@code occurrence} picks which invocation on the line when the same
   * function is called more than once (1-based).
   */
  void stepIntoFunction(String className, String functionName, int occurrence) {
    StoppedFrame frame = stoppedFrame();
    if (frame == null) {
      return;
    }
    sendCustom("custom/stepIntoFunction", new StepIntoFunctionArguments(frame.threadId(), className, functionName, occurrence));
  }

  // --- wire objects for the requests consulo-dap has no type for ---

  static final class EnabledArguments {
    public final boolean enabled;

    EnabledArguments(boolean enabled) {
      this.enabled = enabled;
    }
  }

  static final class StepInTargetsArguments {
    public final int frameId;

    StepInTargetsArguments(int frameId) {
      this.frameId = frameId;
    }
  }

  static final class StepInTargetsResult {
    public StepInTarget[] targets;
  }

  /** A DAP {@code StepInTarget}. */
  public static final class StepInTarget {
    public int id;
    public String label;

    public int getId() {
      return id;
    }

    public String getLabel() {
      return label;
    }
  }

  static final class StepIntoFunctionArguments {
    public final int threadId;
    public final String className;
    public final String functionName;
    public final int occurrence;

    StepIntoFunctionArguments(int threadId, String className, String functionName, int occurrence) {
      this.threadId = threadId;
      this.className = className;
      this.functionName = functionName;
      this.occurrence = occurrence;
    }
  }
}
