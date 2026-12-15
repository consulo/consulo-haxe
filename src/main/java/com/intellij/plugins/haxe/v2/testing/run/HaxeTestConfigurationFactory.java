package com.intellij.plugins.haxe.v2.testing.run;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;

/** Factory of the single Haxe unit-test configuration flavour. */
public class HaxeTestConfigurationFactory extends ConfigurationFactory {

  public HaxeTestConfigurationFactory(ConfigurationType type) {
    super(type);
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.test.configuration.name");
  }

  @Override
  public RunConfiguration createTemplateConfiguration(Project project) {
    return new HaxeTestRunConfiguration(project, this, getDisplayName().get());
  }

  @Override
  public String getId() {
    // must not come from a localized bundle
    return "Haxe Unit Tests";
  }
}
