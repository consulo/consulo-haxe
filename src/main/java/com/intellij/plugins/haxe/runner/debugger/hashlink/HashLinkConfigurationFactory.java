package com.intellij.plugins.haxe.runner.debugger.hashlink;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import icons.HaxeIcons;
import javax.swing.Icon;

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
  public String getName() {
    return HaxeDebuggerBundle.message("hashlink.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.DEBUGGER_HASHLINK;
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
