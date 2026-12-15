package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;
import javax.swing.Icon;

/**
 * The HXCPP (vshaxe debug server) flavour of the Haxe run configuration
 * group (experimental). The runners key on {@link HxcppVshaxeRunConfiguration}, so
 * the other debuggers' runners (legacy hxcpp, Flash, AIR) never see an HXCPP
 * (vshaxe) run and vice versa.
 */
public class HxcppVshaxeConfigurationFactory extends ConfigurationFactory {

  public HxcppVshaxeConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeDebuggerBundle.message("hxcpp.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.DEBUGGER_VSHAXE;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new HxcppVshaxeRunConfiguration(HaxeDebuggerBundle.message("hxcpp.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "HXCPP Application";
  }
}
