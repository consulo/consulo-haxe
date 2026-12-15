package com.intellij.plugins.haxe.runner.debugger.flash;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;
import javax.swing.Icon;

/**
 * The Flash flavour of the Haxe run configuration group. The runners key on
 * {@link FlashRunConfiguration}, so the other flavours never see a Flash run
 * and vice versa.
 */
public class FlashConfigurationFactory extends ConfigurationFactory {

  public FlashConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeDebuggerBundle.message("flash.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new FlashRunConfiguration(HaxeDebuggerBundle.message("flash.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Flash Application";
  }
}
