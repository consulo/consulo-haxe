package com.intellij.plugins.haxe.runner.neko;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.image.Image;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;

/**
 * The Neko flavour of the Haxe run configuration group.
 * <p>
 * Consulo: run-only, through the platform's default program runner (upstream's NekoRunner is not needed).
 */
public class NekoConfigurationFactory extends ConfigurationFactory {

  public NekoConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("neko.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new NekoRunConfiguration(HaxeDebuggerBundle.message("neko.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Neko Application";
  }
}
