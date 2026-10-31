package com.intellij.plugins.haxe.runner.debugger.hashlink;

import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;

/**
 * The HashLink flavour of the Haxe run configuration group (experimental).
 * The runners key on {@link HashLinkRunConfiguration}, so the legacy runners
 * never see a HashLink run and vice versa.
 */
public class HashLinkConfigurationFactory extends ConfigurationFactory {

  public HashLinkConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("hashlink.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
    return icons.HaxeIcons.DEBUGGER_HASHLINK;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new HashLinkRunConfiguration(HaxeDebuggerBundle.message("hashlink.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "HashLink Application";
  }
}
