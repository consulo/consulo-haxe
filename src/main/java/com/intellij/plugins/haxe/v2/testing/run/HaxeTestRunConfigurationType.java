package com.intellij.plugins.haxe.v2.testing.run;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.ConfigurationTypeBase;
import consulo.platform.base.icon.PlatformIconGroup;

/**
 * The Haxe unit-test run configuration type - separate from the Haxe application
 * group so the Run dialog shows it with the platform's test icon, the way other
 * test frameworks appear.
 */
@ExtensionImpl
public class HaxeTestRunConfigurationType extends ConfigurationTypeBase {

  private final HaxeTestConfigurationFactory factory;

  public HaxeTestRunConfigurationType() {
    super("HaxeTestRunConfiguration",
          HaxeBundle.messageValue("haxe.test.configuration.name"),
          HaxeBundle.messageValue("haxe.test.configuration.description"),
          PlatformIconGroup.runconfigurationsJunit());
    factory = new HaxeTestConfigurationFactory(this);
    addFactory(factory);
  }

  public static HaxeTestRunConfigurationType getInstance() {
    return Application.get().getExtensionPoint(ConfigurationType.class).findExtensionOrFail(HaxeTestRunConfigurationType.class);
  }

  public HaxeTestConfigurationFactory getFactory() {
    return factory;
  }
}
