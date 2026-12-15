package com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij;

import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;

/**
 * The HXCPP (IntelliJ debug server) flavour of the Haxe run configuration
 * group: debugs executables compiled with {@code -lib
 * intellij-hxcpp-debug-server}, whose embedded server speaks DAP natively.
 * The runners key on {@link HxcppIntellijRunConfiguration}, so neither the
 * legacy runners nor the vshaxe-adapter runners ever see these runs.
 */
public class HxcppIntellijConfigurationFactory extends ConfigurationFactory {

  public HxcppIntellijConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("hxcpp.intellij.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
    return icons.HaxeIcons.DEBUGGER_HXCPP;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new HxcppIntellijRunConfiguration(
      HaxeDebuggerBundle.message("hxcpp.intellij.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "HXCPP Application (IntelliJ)";
  }
}
