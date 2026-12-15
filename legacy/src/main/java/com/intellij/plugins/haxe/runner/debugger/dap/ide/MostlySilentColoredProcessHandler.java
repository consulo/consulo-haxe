package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.ide.impl.idea.execution.process.ColoredProcessHandler;
import consulo.process.io.BaseOutputReader;

/**
 * {@link ColoredProcessHandler} for the launched app/debuggee: such a
 * process runs long and prints sparsely, and the default output reader
 * busy-polls it (the platform logs a warning naming this override).
 */
public class MostlySilentColoredProcessHandler extends ColoredProcessHandler {

  public MostlySilentColoredProcessHandler(GeneralCommandLine commandLine) throws ExecutionException {
    super(commandLine.createProcess(), commandLine.getCommandLineString());
  }

  @Override
  protected BaseOutputReader.Options readerOptions() {
    return BaseOutputReader.Options.forMostlySilentProcess();
  }
}
