package com.intellij.plugins.haxe.runner.debugger.flash;

import consulo.execution.ui.console.Filter;
import consulo.execution.ui.console.HyperlinkInfo;
import consulo.process.ProcessHandler;
import consulo.process.ProcessOutputTypes;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.console.ConsoleViewContentType;
import consulo.ui.ex.action.AnAction;
import consulo.ide.impl.idea.openapi.util.Disposer;
import consulo.util.dataholder.Key;
import javax.swing.JComponent;
import org.jspecify.annotations.Nullable;
import consulo.disposer.Disposer;

/**
 * The debug-session console of a flash-family TEST session: everything the
 * Flex debug process prints — fdb-relayed {@code [trace] } lines carrying the
 * TeamCity test protocol, its state messages, adl's own output — is rerouted
 * into the synthetic process handler the SM test console is attached to, so
 * the test tree builds while fdb owns the real process. The SM view renders
 * the session tab (all other calls delegate to it); print never reaches it
 * directly, because {@code ConsoleView.print} bypasses SM parsing.
 */
class FdbTestConsoleBridge implements ConsoleView {

  private final ConsoleView testConsole;
  private final ProcessHandler testOutputSink;

  FdbTestConsoleBridge(ConsoleView testConsole, ProcessHandler testOutputSink) {
    this.testConsole = testConsole;
    this.testOutputSink = testOutputSink;
  }

  @Override
  public void print(String text, ConsoleViewContentType contentType) {
    Key<?> outputType = contentType == ConsoleViewContentType.ERROR_OUTPUT
                        ? ProcessOutputTypes.STDERR
                        : ProcessOutputTypes.STDOUT;
    testOutputSink.notifyTextAvailable(unwrapTraceLines(text), outputType);
  }

  /** fdb prefixes every app trace line with "[trace] " — stripped so the TeamCity messages start the line, as the converter expects. */
  static String unwrapTraceLines(String text) {
    // the literal marker at the start of any line within the chunk
    return text.replaceAll("(?m)^\\[trace] ", "");
  }

  /** Ends the synthetic test process so the SM view finalizes its test tree. */
  void endTestOutput() {
    if (!testOutputSink.isProcessTerminated()) {
      testOutputSink.destroyProcess();
    }
  }

  @Override
  public void attachToProcess(ProcessHandler processHandler) {
    // already attached to the sink; the debug framework's attach (the fdb
    // handler, which never broadcasts output) must not rebind the printer
  }

  @Override
  public void clear() {
    testConsole.clear();
  }

  @Override
  public void scrollTo(int offset) {
    testConsole.scrollTo(offset);
  }

  @Override
  public void setOutputPaused(boolean value) {
    testConsole.setOutputPaused(value);
  }

  @Override
  public boolean isOutputPaused() {
    return testConsole.isOutputPaused();
  }

  @Override
  public boolean hasDeferredOutput() {
    return testConsole.hasDeferredOutput();
  }

  @Override
  public void performWhenNoDeferredOutput(Runnable runnable) {
    testConsole.performWhenNoDeferredOutput(runnable);
  }

  @Override
  public void setHelpId(String helpId) {
    testConsole.setHelpId(helpId);
  }

  @Override
  public void addMessageFilter(Filter filter) {
    testConsole.addMessageFilter(filter);
  }

  @Override
  public void printHyperlink(String hyperlinkText, @Nullable HyperlinkInfo info) {
    testConsole.printHyperlink(hyperlinkText, info);
  }

  @Override
  public int getContentSize() {
    return testConsole.getContentSize();
  }

  @Override
  public boolean canPause() {
    return testConsole.canPause();
  }

  @Override
  public AnAction [] createConsoleActions() {
    return testConsole.createConsoleActions();
  }

  @Override
  public void allowHeavyFilters() {
    testConsole.allowHeavyFilters();
  }

  @Override
  public JComponent getComponent() {
    return testConsole.getComponent();
  }

  @Override
  public JComponent getPreferredFocusableComponent() {
    return testConsole.getPreferredFocusableComponent();
  }

  @Override
  public void dispose() {
    endTestOutput();
    Disposer.dispose(testConsole);
  }
}
