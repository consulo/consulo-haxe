package com.intellij.plugins.haxe.runner.debugger;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.ToggleAction;
import consulo.application.dumb.DumbAware;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.execution.debug.XDebugSession;
import java.util.function.Consumer;

/**
 * The Variables-view settings (gear) toggle "Render Objects with
 * toString()", registered per debug session via {@code
 * XDebugProcess.registerAdditionalActions}. Reads/writes the PROJECT-level
 * {@link HaxeDebuggerSettings} and pushes a flip to THIS session's backend
 * through {@code push} — the debug process sends the custom
 * {@code custom/setToStringRendering} request and rebuilds the views, so
 * the current stop re-renders without a restart. Sessions started later
 * pick the setting up at launch.
 */
public final class HaxeToStringRenderToggleAction extends ToggleAction implements DumbAware {
  private final XDebugSession session;
  private final Consumer<Boolean> push;

  public HaxeToStringRenderToggleAction(XDebugSession session, Consumer<Boolean> push) {
    super(HaxeDebuggerBundle.message("haxe.debugger.render.tostring"),
          HaxeDebuggerBundle.message("haxe.debugger.render.tostring.description"), null);
    this.session = session;
    this.push = push;
  }

  @Override
  public boolean isSelected(AnActionEvent e) {
    return HaxeDebuggerSettings.getInstance(session.getProject()).isRenderObjectsWithToString();
  }

  @Override
  public void setSelected(AnActionEvent e, boolean selected) {
    HaxeDebuggerSettings.getInstance(session.getProject()).setRenderObjectsWithToString(selected);
    push.accept(selected);
  }

  @Override
  public ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.BGT;
  }
}
