package com.intellij.plugins.haxe.runner.debugger.interp;

import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;

/**
 * The Haxe INTERPRETER flavour of the Haxe run configuration group
 * (experimental): runs a compilation on the compiler's built-in eval VM —
 * either interpreting a program ({@code --interp}) or executing a build whose
 * MACROS are the debug target. Debugging needs no library or runtime: the
 * debug server lives inside haxe itself (haxe 4.0+).
 */
public class InterpConfigurationFactory extends ConfigurationFactory {

  public InterpConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("interp.runner.configuration.name");
  }

  @Override
  public Image getIcon() {
    return icons.HaxeIcons.DEBUGGER_EVAL;
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new InterpRunConfiguration(HaxeDebuggerBundle.message("interp.runner.configuration.name"), project, this);
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Haxe Interpreter";
  }
}
