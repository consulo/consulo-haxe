package com.intellij.plugins.haxe.v2.testing.run;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.application.AllIcons;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.util.collection.ContainerUtil;

import javax.swing.*;

/**
 * The Haxe unit-test run configuration type - separate from the Haxe application
 * group so the Run dialog shows it with the platform's test icon, the way other
 * test frameworks appear.
 */
public class HaxeTestRunConfigurationType implements ConfigurationType {

  private final HaxeTestConfigurationFactory factory = new HaxeTestConfigurationFactory(this);

  public static HaxeTestRunConfigurationType getInstance() {
    return ContainerUtil.findInstance(CONFIGURATION_TYPE_EP.getExtensionList(), HaxeTestRunConfigurationType.class);
  }

  public HaxeTestConfigurationFactory getFactory() {
    return factory;
  }

  @Override
  public String getDisplayName() {
    return HaxeBundle.message("haxe.test.configuration.name");
  }

  @Override
  public String getConfigurationTypeDescription() {
    return HaxeBundle.message("haxe.test.configuration.description");
  }

  @Override
  public Icon getIcon() {
    return AllIcons.RunConfigurations.Junit;
  }

  @Override
  public String getId() {
    return "HaxeTestRunConfiguration";
  }

  @Override
  public ConfigurationFactory[] getConfigurationFactories() {
    return new ConfigurationFactory[]{factory};
  }
}
