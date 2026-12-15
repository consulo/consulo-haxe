/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.runner;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.runner.debugger.browser.BrowserConfigurationFactory;
import com.intellij.plugins.haxe.runner.debugger.hashlink.HashLinkConfigurationFactory;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij.HxcppIntellijConfigurationFactory;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe.HxcppVshaxeConfigurationFactory;
import com.intellij.plugins.haxe.runner.debugger.interp.InterpConfigurationFactory;
import com.intellij.plugins.haxe.runner.neko.NekoConfigurationFactory;
import com.intellij.plugins.haxe.runner.nodejs.NodeConfigurationFactory;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.ConfigurationTypeBase;

/**
 * The Haxe run configurations, one factory per target.
 * <p>
 * Consulo: only the ported targets are registered - see legacy/ for the rest (Flash and AIR included).
 */
@ExtensionImpl
public class HaxeRunConfigurationType extends ConfigurationTypeBase {
  public HaxeRunConfigurationType() {
    super("HaxeApplicationRunConfiguration",
          HaxeBundle.messageValue("haxe.runner.group.name"),
          HaxeBundle.messageValue("haxe.runner.group.description"),
          icons.HaxeIcons.HAXE_LOGO);
    addFactory(new HashLinkConfigurationFactory(this));
    addFactory(new HxcppIntellijConfigurationFactory(this));
    addFactory(new HxcppVshaxeConfigurationFactory(this));
    addFactory(new InterpConfigurationFactory(this));
    addFactory(new NodeConfigurationFactory(this));
    addFactory(new com.intellij.plugins.haxe.v2.runconfig.HaxeActionConfigurationFactory(this));
    addFactory(new NekoConfigurationFactory(this));
    addFactory(new BrowserConfigurationFactory(this));
  }

  public static HaxeRunConfigurationType getInstance() {
    return Application.get().getExtensionPoint(ConfigurationType.class).findExtensionOrFail(HaxeRunConfigurationType.class);
  }

  /** The factory of the given flavour — for the tool window paths that create configurations. */
  public <T extends ConfigurationFactory> T getFactory(Class<T> factoryClass) {
    for (ConfigurationFactory factory : getConfigurationFactories()) {
      if (factoryClass.isInstance(factory)) {
        return factoryClass.cast(factory);
      }
    }
    throw new IllegalArgumentException("No factory " + factoryClass.getName());
  }
}
