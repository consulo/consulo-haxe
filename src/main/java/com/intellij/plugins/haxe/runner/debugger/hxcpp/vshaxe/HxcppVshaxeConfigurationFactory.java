package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.image.Image;
import icons.HaxeIcons;

/**
 * The HXCPP (vshaxe debug server) flavour of the Haxe run configuration
 * group: debugs executables compiled with {@code -lib hxcpp-debug-server}
 * through the in-process {@code HxcppDebugAdapter}. The runners key on
 * {@link HxcppVshaxeRunConfiguration}.
 */
public class HxcppVshaxeConfigurationFactory extends ConfigurationFactory {

  public HxcppVshaxeConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("hxcpp.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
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
