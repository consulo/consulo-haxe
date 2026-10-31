package com.intellij.plugins.haxe.v2.runconfig;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import icons.HaxeIcons;

import javax.swing.*;

/**
 * The build file action flavour of the Haxe run configuration group (v2): runs
 * one action of a build file, resolved live from the tool window configuration.
 */
public class HaxeActionConfigurationFactory extends ConfigurationFactory {

  public HaxeActionConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeBundle.message("haxe.action.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new HaxeActionRunConfiguration(project, this, HaxeBundle.message("haxe.action.configuration.name"));
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Haxe Action";
  }
}
