package com.intellij.plugins.haxe.runner.debugger.hxcpp.legacy;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;
import javax.swing.Icon;

/**
 * The legacy-HXCPP flavour of the Haxe run configuration group. Keeps the
 * historical factory id {@code Haxe Application}, so run configurations saved
 * by earlier plugin versions still resolve to this flavour (the platform
 * matches saved configurations to factories by id).
 */
public class LegacyHxcppConfigurationFactory extends ConfigurationFactory {

  public LegacyHxcppConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeDebuggerBundle.message("legacy.hxcpp.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new LegacyHxcppRunConfiguration(
      HaxeDebuggerBundle.message("legacy.hxcpp.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle - and must stay the historical
    // value so previously saved configurations keep resolving
    return "Haxe Application";
  }
}
