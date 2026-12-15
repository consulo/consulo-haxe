package com.intellij.plugins.haxe.v2.testing.run;

import consulo.execution.executor.Executor;
import consulo.execution.test.TestConsoleProperties;
import consulo.execution.test.sm.SMCustomMessagesParsing;
import consulo.execution.test.sm.runner.OutputToGeneralTestEventsConverter;
import consulo.execution.test.sm.runner.SMTRunnerConsoleProperties;
import consulo.execution.test.sm.runner.SMTestLocator;

/**
 * Console properties for Haxe unit-test runs: the {@link HaxeTestLocator} for
 * click-through ({@code haxe:test}, {@code haxe:tink} and {@code haxe:buddy}
 * hints), and the converter injecting location hints into utest's hint-less
 * TeamCity stream.
 */
public final class HaxeTestConsoleProperties extends SMTRunnerConsoleProperties implements SMCustomMessagesParsing {

  public HaxeTestConsoleProperties(HaxeTestRunConfiguration configuration, Executor executor) {
    super(configuration, HaxeTestRunConfiguration.TEST_FRAMEWORK_NAME, executor);
  }

  @Override
  public SMTestLocator getTestLocator() {
    return HaxeTestLocator.INSTANCE;
  }

  @Override
  public OutputToGeneralTestEventsConverter createTestEventsConverter(String testFrameworkName,
                                                                      TestConsoleProperties consoleProperties) {
    return new HaxeTestEventsConverter(testFrameworkName, consoleProperties);
  }
}
