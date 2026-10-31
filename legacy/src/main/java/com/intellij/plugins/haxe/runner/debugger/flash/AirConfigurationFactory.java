package com.intellij.plugins.haxe.runner.debugger.flash;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;
import javax.swing.Icon;

/**
 * The AIR flavour of the Haxe run configuration group. The runners key on
 * {@link AirRunConfiguration}, so the other flavours never see an AIR run
 * and vice versa.
 */
public class AirConfigurationFactory extends ConfigurationFactory {

  public AirConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeDebuggerBundle.message("air.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new AirRunConfiguration(HaxeDebuggerBundle.message("air.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "AIR Application";
  }
}
