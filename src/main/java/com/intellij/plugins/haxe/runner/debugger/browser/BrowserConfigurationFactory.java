package com.intellij.plugins.haxe.runner.debugger.browser;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import javax.swing.Icon;

import icons.HaxeIcons;

/**
 * The browser (haxe -js) flavour of the Haxe run configuration group
 * (experimental). The debug runner keys on {@link BrowserRunConfiguration},
 * so no other runner ever sees a browser run and vice versa.
 */
public class BrowserConfigurationFactory extends ConfigurationFactory {

  public BrowserConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public String getName() {
    return HaxeDebuggerBundle.message("browser.runner.configuration.name");
  }

  @Override
  public Icon getIcon() {
    return HaxeIcons.DEBUGGER_WEB;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new BrowserRunConfiguration(HaxeDebuggerBundle.message("browser.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Haxe Web Browser";
  }
}
