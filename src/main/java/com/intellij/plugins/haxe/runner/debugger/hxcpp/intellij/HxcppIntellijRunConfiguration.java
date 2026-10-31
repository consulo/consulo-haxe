package com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij;

import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableFragment;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.project.Project;

import java.util.List;

/**
 * Runs an HXCPP executable built with the IntelliJ debug server
 * ({@code -lib intellij-hxcpp-debug-server}); Debug connects to that server
 * over DAP, see {@link HxcppIntellijDebugRunner}.
 * <p>
 * Consulo: profiling (upstream HaxeProfilableRunConfiguration) is not ported yet.
 */
public class HxcppIntellijRunConfiguration extends DapExecutableRunConfigurationBase {

  public HxcppIntellijRunConfiguration(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return List.of(new DapExecutableFragment());
  }
}
