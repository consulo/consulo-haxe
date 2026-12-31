package com.intellij.plugins.haxe.runner.debugger.exceptions;

import consulo.execution.debug.breakpoint.XBreakpoint;
import consulo.execution.debug.breakpoint.ui.XBreakpointCustomPropertiesPanel;
import consulo.haxe.localize.HaxeDebuggerBundleLocalize;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.LabeledLayout;
import consulo.ui.layout.Layout;
import consulo.ui.layout.VerticalLayout;

/**
 * The "Notifications" section of a Haxe exception breakpoint's editor,
 * modelled on the Java debugger's: checkboxes selecting which stops the
 * "Any exception" breakpoint produces. Hidden for per-class breakpoints —
 * those always mean "stop when this class is thrown, caught or not"
 * (the backends cannot type-filter an uncaught or critical stop).
 */
final class HaxeExceptionBreakpointPropertiesPanel
  extends XBreakpointCustomPropertiesPanel<XBreakpoint<HaxeExceptionBreakpointProperties>> {

  private final CheckBox caught = CheckBox.create(HaxeDebuggerBundleLocalize.haxeDebuggerExceptionBreakpointCaught());
  private final CheckBox uncaught = CheckBox.create(HaxeDebuggerBundleLocalize.haxeDebuggerExceptionBreakpointUncaught());
  private final CheckBox critical = CheckBox.create(HaxeDebuggerBundleLocalize.haxeDebuggerExceptionBreakpointCritical());
  private final Layout panel;

  @RequiredUIAccess
  HaxeExceptionBreakpointPropertiesPanel() {
    VerticalLayout layout = VerticalLayout.create();
    layout.add(caught);
    layout.add(uncaught);
    layout.add(critical);
    panel = LabeledLayout.create(HaxeDebuggerBundleLocalize.haxeDebuggerExceptionBreakpointNotifications(), layout);
  }

  @Override
  @RequiredUIAccess
  public Component getUIComponent() {
    return panel;
  }

  @Override
  @RequiredUIAccess
  public void loadFrom(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint) {
    HaxeExceptionBreakpointProperties properties = breakpoint.getProperties();
    boolean typed = properties == null || properties.isTyped();
    panel.setVisible(!typed);
    if (properties != null) {
      caught.setValue(properties.notifyCaught, false);
      uncaught.setValue(properties.notifyUncaught, false);
      critical.setValue(properties.notifyCritical, false);
    }
  }

  @Override
  @RequiredUIAccess
  public void saveTo(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint) {
    HaxeExceptionBreakpointProperties properties = breakpoint.getProperties();
    if (properties == null || properties.isTyped()) {
      return; // per-class breakpoints have no notification choices
    }
    boolean changed = properties.notifyCaught != caught.getValueOrError()
                      || properties.notifyUncaught != uncaught.getValueOrError()
                      || properties.notifyCritical != critical.getValueOrError();
    properties.notifyCaught = caught.getValueOrError();
    properties.notifyUncaught = uncaught.getValueOrError();
    properties.notifyCritical = critical.getValueOrError();

    if (changed && breakpoint.isEnabled()) {
      // forces an "update state and notify" so the debugger can update its internal state
      breakpoint.setEnabled(false);
      breakpoint.setEnabled(true);
    }
  }
}
