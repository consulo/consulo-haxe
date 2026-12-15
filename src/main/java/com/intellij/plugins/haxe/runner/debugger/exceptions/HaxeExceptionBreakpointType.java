package com.intellij.plugins.haxe.runner.debugger.exceptions;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.execution.debug.XBreakpointManager;
import consulo.execution.debug.XDebuggerManager;
import consulo.execution.debug.XDebuggerUtil;
import consulo.execution.debug.breakpoint.XBreakpoint;
import consulo.execution.debug.breakpoint.XBreakpointType;
import consulo.execution.debug.breakpoint.ui.XBreakpointCustomPropertiesPanel;
import consulo.execution.debug.icon.ExecutionDebugIconGroup;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.ex.awt.Messages;
import consulo.ui.image.Image;
import org.jspecify.annotations.Nullable;

import javax.swing.JComponent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * The single "Haxe Exception Breakpoints" category, shared by every DAP
 * debugger whose backend supports exception filters (HashLink, HXCPP, eval,
 * browser, Node.js) and modelled on the Java debugger's:
 *
 * <ul>
 *   <li>the DEFAULT breakpoint is "Any exception", whose Notifications panel
 *       ({@link HaxeExceptionBreakpointPropertiesPanel}) selects caught /
 *       uncaught / critical-error stops;</li>
 *   <li>the "+" button adds per-class breakpoints ("Exception: my.ConfigError")
 *       that stop when that class or a subclass is thrown, caught or not.</li>
 * </ul>
 *
 * Each debug process maps the enabled breakpoints onto its own wire filters
 * (HashLink: all/uncaught/vm + filterTypes; HXCPP: thrown/uncaught/critical +
 * filterTypes). Per-target nuance: on HXCPP, caught-throw and per-class stops
 * see the {@code haxe.Exception} hierarchy only — raw-value throws
 * ({@code throw "str"}) are invisible until uncaught.
 */
@ExtensionImpl
public class HaxeExceptionBreakpointType
  extends XBreakpointType<XBreakpoint<HaxeExceptionBreakpointProperties>, HaxeExceptionBreakpointProperties> {

  public HaxeExceptionBreakpointType() {
    super("haxe-exception", HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoints.title"));
  }

  @Override
  public String getDisplayText(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint) {
    HaxeExceptionBreakpointProperties properties = breakpoint.getProperties();
    return properties != null && properties.isTyped()
           ? HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.typed", properties.className)
           : HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.any");
  }

  @Override
  public @Nullable HaxeExceptionBreakpointProperties createProperties() {
    return new HaxeExceptionBreakpointProperties();
  }

  // the lightning-bolt exception icons, like the Java debugger's
  @Override
  public Image getEnabledIcon() {
    return ExecutionDebugIconGroup.breakpointBreakpointexception();
  }

  @Override
  public Image getDisabledIcon() {
    return ExecutionDebugIconGroup.breakpointBreakpointexceptiondisabled();
  }

  @Override
  public @Nullable XBreakpointCustomPropertiesPanel<XBreakpoint<HaxeExceptionBreakpointProperties>> createCustomPropertiesPanel(
    Project project) {
    return new HaxeExceptionBreakpointPropertiesPanel();
  }

  /** The undeletable "Any exception" entry every project gets. */
  @Override
  public XBreakpoint<HaxeExceptionBreakpointProperties> createDefaultBreakpoint(
    XBreakpointCreator<HaxeExceptionBreakpointProperties> creator) {
    // INTENTIONALLY enabled by default (unlike Java's "Any exception"):
    // uncaught + critical stops on, caught off — see the properties' field defaults
    return creator.createBreakpoint(new HaxeExceptionBreakpointProperties());
  }

  @Override
  public boolean isAddBreakpointButtonVisible() {
    return true;
  }

  /**
   * Builds the {@code setExceptionBreakpoints} request from the CURRENT state
   * of the exception breakpoints in the breakpoint manager (the single source
   * of truth): a session started with breakpoints already enabled (e.g. after
   * an IDE restart) arms them the same way as a live toggle. The "Any
   * exception" breakpoint's Notifications checkboxes map onto the given wire
   * words — each backend speaks its own vocabulary for the same three
   * meanings — and per-class breakpoints go as filterTypes, matched
   * debuggee-side against the thrown value's class chain.
   */
  public static ExceptionFilters buildFilters(Project project,
                                              String caughtWord,
                                              String uncaughtWord,
                                              String criticalWord) {
    List<String> filters = new ArrayList<>();
    List<String> filterTypes = new ArrayList<>();
    ReadAction.nonBlocking((Callable<Void>)() -> {
      collectEnabled(project, properties -> {
        if (properties.isTyped()) {
          filterTypes.add(properties.className.trim());
        }
        else {
          if (properties.notifyCaught) {
            filters.add(caughtWord);
          }
          if (properties.notifyUncaught) {
            filters.add(uncaughtWord);
          }
          if (properties.notifyCritical) {
            filters.add(criticalWord);
          }
        }
      });
      return null;
    }).executeSynchronously();
    return new ExceptionFilters(filters.toArray(String[]::new), filterTypes.toArray(String[]::new));
  }

  /**
   * The {@code setExceptionBreakpoints} arguments; {@code filterTypes} is the
   * Haxe servers' extension for per-class breakpoints.
   * <p>
   * Consulo: a plain argument object for consulo-dap's generic request.
   */
  public static final class ExceptionFilters {
    public final String[] filters;
    public final String[] filterTypes;

    ExceptionFilters(String[] filters, String[] filterTypes) {
      this.filters = filters;
      this.filterTypes = filterTypes;
    }
  }

  /**
   * Runs `consumer` for every ENABLED Haxe exception breakpoint's properties —
   * the one loop the wire filters are built from. Call inside a read action.
   */
  public static void collectEnabled(Project project,
                                    Consumer<HaxeExceptionBreakpointProperties> consumer) {
    XBreakpointType<?, ?> type = XDebuggerUtil.getInstance()
      .findBreakpointType(HaxeExceptionBreakpointType.class);
    if (type == null) {
      return;
    }
    XBreakpointManager manager = XDebuggerManager.getInstance(project).getBreakpointManager();
    for (XBreakpoint<?> breakpoint : manager.getBreakpoints(type)) {
      if (breakpoint.isEnabled()
          && breakpoint.getProperties() instanceof HaxeExceptionBreakpointProperties properties) {
        consumer.accept(properties);
      }
    }
  }

  @Override
  public @Nullable XBreakpoint<HaxeExceptionBreakpointProperties> addBreakpoint(Project project, JComponent parentComponent) {
    String input = Messages.showInputDialog(project,
                                            HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.add.message"),
                                            HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.add.title"),
                                            PlatformIconGroup.generalQuestiondialog());
    if (input == null || input.isBlank()) {
      return null;
    }
    String className = input.trim();
    return WriteAction.compute(() -> {
      XBreakpointManager manager = XDebuggerManager.getInstance(project).getBreakpointManager();
      HaxeExceptionBreakpointProperties properties = new HaxeExceptionBreakpointProperties();
      properties.className = className;
      return manager.addBreakpoint(this, properties);
    });
  }
}
