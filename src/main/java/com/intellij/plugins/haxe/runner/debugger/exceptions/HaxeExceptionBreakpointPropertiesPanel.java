package com.intellij.plugins.haxe.runner.debugger.exceptions;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.ui.ex.awt.IdeBorderFactory;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.execution.debug.breakpoint.XBreakpoint;
import consulo.execution.debug.breakpoint.ui.XBreakpointCustomPropertiesPanel;
import java.awt.GridLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * The "Notifications" section of a Haxe exception breakpoint's editor,
 * modelled on the Java debugger's: checkboxes selecting which stops the
 * "Any exception" breakpoint produces. Hidden for per-class breakpoints —
 * those always mean "stop when this class is thrown, caught or not"
 * (the backends cannot type-filter an uncaught or critical stop).
 */
final class HaxeExceptionBreakpointPropertiesPanel
  extends XBreakpointCustomPropertiesPanel<XBreakpoint<HaxeExceptionBreakpointProperties>> {

  private final JBCheckBox caught = new JBCheckBox(HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.caught"));
  private final JBCheckBox uncaught = new JBCheckBox(HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.uncaught"));
  private final JBCheckBox critical = new JBCheckBox(HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.critical"));
  private final JPanel panel;

  HaxeExceptionBreakpointPropertiesPanel() {
    panel = new JPanel(new GridLayout(0, 1));
    panel.setBorder(IdeBorderFactory.createTitledBorder(HaxeDebuggerBundle.message("haxe.debugger.exception.breakpoint.notifications")));
    panel.add(caught);
    panel.add(uncaught);
    panel.add(critical);
  }

  @Override
  public JComponent getComponent() {
    return panel;
  }

  @Override
  public void loadFrom(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint) {
    HaxeExceptionBreakpointProperties properties = breakpoint.getProperties();
    boolean typed = properties == null || properties.isTyped();
    panel.setVisible(!typed);
    if (properties != null) {
      caught.setSelected(properties.notifyCaught);
      uncaught.setSelected(properties.notifyUncaught);
      critical.setSelected(properties.notifyCritical);
    }
  }

  @Override
  public void saveTo(XBreakpoint<HaxeExceptionBreakpointProperties> breakpoint) {
    HaxeExceptionBreakpointProperties properties = breakpoint.getProperties();
    if (properties == null || properties.isTyped()) {
      return; // per-class breakpoints have no notification choices
    }
    boolean changed = properties.notifyCaught != caught.isSelected()
                      || properties.notifyUncaught != uncaught.isSelected()
                      || properties.notifyCritical != critical.isSelected();
    properties.notifyCaught = caught.isSelected();
    properties.notifyUncaught = uncaught.isSelected();
    properties.notifyCritical = critical.isSelected();

    if (changed && breakpoint.isEnabled()) {
      // forces an "update state and notify" so the debugger can update its internal state
      breakpoint.setEnabled(false);
      breakpoint.setEnabled(true);
    }
  }
}
