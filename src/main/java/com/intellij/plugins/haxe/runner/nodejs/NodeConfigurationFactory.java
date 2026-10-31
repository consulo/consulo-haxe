package com.intellij.plugins.haxe.runner.nodejs;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;

import javax.swing.Icon;

/** The Node.js flavour of the Haxe run configuration group; {@link NodeRunner} keys on its configurations. */
public class NodeConfigurationFactory extends ConfigurationFactory {

  public NodeConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeDebuggerBundle.message("node.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new NodeRunConfiguration(HaxeDebuggerBundle.message("node.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Node.js Application";
  }
}
