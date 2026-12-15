package com.intellij.plugins.haxe.runner.debugger.hashlink;

import consulo.application.ApplicationManager;
import consulo.execution.debugger.dap.DAPStackFrame;
import consulo.execution.debugger.dap.protocol.Variable;
import consulo.ui.ex.awt.JBScrollPane;
import consulo.ui.ex.awt.table.TableView;
import consulo.ui.ex.awt.ColumnInfo;
import consulo.ui.ex.awt.table.ListTableModel;
import consulo.execution.debug.event.XDebugSessionListener;
import consulo.execution.debug.frame.XStackFrame;
import java.awt.BorderLayout;
import javax.swing.JPanel;
import org.jspecify.annotations.Nullable;

/**
 * The "Registers" tab of the Debug tool window: a flat name/value/type table
 * of the adapter's Registers scope (HL bytecode registers of the selected
 * frame, plus SP/BP/IP/FLAGS on the top frame). Refreshes on every stop and on
 * frame selection; keeps the last values while the debuggee runs.
 * <p>
 * Consulo: consulo-dap has no Set Value request, so the upstream refresh after
 * a register write is gone.
 */
final class HashLinkRegistersPanel extends JPanel implements XDebugSessionListener {
  private static final ColumnInfo<Variable, String> REGISTER = new ColumnInfo<>("Register") {
    @Override
    public @Nullable String valueOf(Variable variable) {
      return variable.name;
    }
  };
  private static final ColumnInfo<Variable, String> VALUE = new ColumnInfo<>("Value") {
    @Override
    public @Nullable String valueOf(Variable variable) {
      return variable.value;
    }
  };
  private static final ColumnInfo<Variable, String> TYPE = new ColumnInfo<>("Type") {
    @Override
    public @Nullable String valueOf(Variable variable) {
      return variable.type;
    }
  };

  private final HashLinkDebugProcess process;
  private final ListTableModel<Variable> model =
    new ListTableModel<>(REGISTER, VALUE, TYPE);

  HashLinkRegistersPanel(HashLinkDebugProcess process) {
    super(new BorderLayout());
    this.process = process;
    TableView<Variable> table = new TableView<>(model);
    table.setShowGrid(false);
    add(new JBScrollPane(table), BorderLayout.CENTER);
  }

  // --- XDebugSessionListener (called on arbitrary threads) ---

  @Override
  public void sessionPaused() {
    refresh();
  }

  @Override
  public void stackFrameChanged() {
    refresh();
  }

  /** Re-reads the current frame's registers. */
  void refresh() {
    XStackFrame current = process.getSession().getCurrentStackFrame();
    if (!(current instanceof DAPStackFrame frame)) {
      return;
    }
    // Consulo: upstream's blocking scopes/variables on the request thread -> the async DAP requests
    process.requestRegisters(frame.getFrameId()).whenComplete((rows, error) -> {
      if (error == null) {
        ApplicationManager.getApplication().invokeLater(() -> model.setItems(rows));
      }
    });
  }
}
