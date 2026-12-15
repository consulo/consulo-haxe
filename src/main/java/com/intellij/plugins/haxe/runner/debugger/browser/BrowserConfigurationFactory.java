package com.intellij.plugins.haxe.runner.debugger.browser;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.image.Image;
import icons.HaxeIcons;

/** The web browser flavour of the Haxe run configuration group; the runners key on {@link BrowserRunConfiguration}. */
public class BrowserConfigurationFactory extends ConfigurationFactory {

  public BrowserConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("browser.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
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
