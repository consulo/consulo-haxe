package com.intellij.plugins.haxe.profiler.bridge;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.configurable.ApplicationConfigurable;
import consulo.execution.profiler.ProfilerConfigurableIds;
import consulo.execution.profiler.configuration.EditProfilerConfigurationComponent;
import consulo.localize.LocalizeValue;
import jakarta.inject.Inject;

/**
 * The "Haxe Profiler" page under the platform's Profiler settings: the
 * platform's stock configurations editor filtered to the Haxe language
 * group. Every language ships its own page this way. Each Haxe
 * configuration renders its own form.
 */
// Consulo: an ApplicationConfigurable extension instead of upstream's ConfigurableProvider
@ExtensionImpl
public class HaxeProfilerConfigurableProvider extends EditProfilerConfigurationComponent implements ApplicationConfigurable {

  /** The group the Haxe configuration types report; also this page's id. */
  public static final String LANGUAGE_SETTINGS_GROUP = "profiler.haxe";

  @Inject
  public HaxeProfilerConfigurableProvider(Application application) {
    super(application, LANGUAGE_SETTINGS_GROUP, null);
  }

  @Override
  public String getId() {
    return LANGUAGE_SETTINGS_GROUP;
  }

  @Override
  public String getParentId() {
    return ProfilerConfigurableIds.GROUP;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.configurable.name");
  }
}
