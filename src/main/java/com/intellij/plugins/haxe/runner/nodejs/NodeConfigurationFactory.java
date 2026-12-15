package com.intellij.plugins.haxe.runner.nodejs;

import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;


/** The Node.js flavour of the Haxe run configuration group; {@link NodeRunner} keys on its configurations. */
public class NodeConfigurationFactory extends ConfigurationFactory {

  public NodeConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("node.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
    return icons.HaxeIcons.HAXE_LOGO;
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
