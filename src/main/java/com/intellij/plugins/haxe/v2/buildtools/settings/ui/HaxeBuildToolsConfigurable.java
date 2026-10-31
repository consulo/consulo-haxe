package com.intellij.plugins.haxe.v2.buildtools.settings.ui;

import consulo.disposer.Disposable;
import consulo.ui.ModalityState;
import consulo.application.ReadAction;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.configurable.SearchableConfigurable;
import consulo.project.Project;
import com.intellij.openapi.projectRoots.ProjectJdkTable;
import consulo.content.bundle.Sdk;
import consulo.disposer.Disposer;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkType;
import com.intellij.plugins.haxe.util.HaxeModuleDetection;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeCompilationServerManager;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeDisplayProcessManager;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibrarySync;
import com.intellij.plugins.haxe.v2.buildtools.projectmodel.HaxeModuleSdkApplier;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildToolSettings;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildSettingsListener;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeEnvironmentStore;
import consulo.application.util.concurrent.AppExecutorUtil;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import consulo.disposer.Disposer;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

/**
 * Settings page under Build, Execution, Deployment | Build Tools | Haxe.
 */
@ExtensionImpl
public final class HaxeBuildToolsConfigurable implements SearchableConfigurable {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public String getParentId() {
    return "build";
  }


  public static final String ID = "settings.haxe.build.tools";

  private final Project project;
  private HaxeBuildToolsSettingsPanel panel;
  private Disposable validatorsDisposable;

  public HaxeBuildToolsConfigurable(Project project) {
    this.project = project;
  }

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.build.tools.configurable.name");
  }

  @Override
  public @Nullable JComponent createComponent() {
    if (panel == null) {
      panel = new HaxeBuildToolsSettingsPanel();
      panel.addSdkSelectionListener(this::updateInheritedDefaults);
      // before reset() fills the fields, so a stored path that does not resolve warns on open
      validatorsDisposable = Disposer.newDisposable();
      panel.registerValidators(validatorsDisposable);
    }
    reset();
    return panel.getComponent();
  }

  /** The grayed defaults the empty overrides inherit, recomputed for the SDK currently selected in the panel. */
  private void updateInheritedDefaults() {
    HaxeBuildToolsSettingsPanel currentPanel = panel;
    String sdkName = currentPanel.getSelectedSdkName();
    // the defaults probe every PATH directory on disk - computed off the EDT,
    // or a slow/network PATH freezes the settings dialog on each SDK change
    ReadAction.nonBlocking(() -> HaxeToolPathResolver.inheritedRuntimeDefaults(sdkName))
      .expireWhen(() -> panel != currentPanel)
      .finishOnUiThread(ModalityState.defaultModalityState(), defaults -> {
        boolean selectionUnchanged = Objects.equals(sdkName, currentPanel.getSelectedSdkName());
        if (selectionUnchanged) {
          currentPanel.setInheritedDefaults(defaults);
        }
      })
      .submit(AppExecutorUtil.getAppExecutorService());
  }

  @Override
  public boolean isModified() {
    if (panel == null) return false;
    HaxeBuildToolSettings settings = getSettings();
    return !Objects.equals(panel.getSelectedSdkName(), settings.getSdkName())
           || !panel.getHaxelibPath().equals(settings.getHaxelibPath())
           || !panel.getNekoPath().equals(settings.getNekoPath())
           || !panel.getHashlinkPath().equals(settings.getHashlinkPath())
           || !panel.getNodePath().equals(settings.getNodePath())
           || !panel.getFlashPlayerPath().equals(settings.getFlashPlayerPath())
           || !panel.getFlexSdkName().equals(settings.getFlexSdkName())
           || panel.isServerEnabled() != settings.isCompilationServerEnabled()
           || panel.getServerPort() != settings.getCompilationServerPort()
           || !panel.getServerArguments().equals(settings.getCompilationServerArguments())
           || panel.isLiveTestReporting() != settings.isLiveTestReporting();
  }

  @Override
  public void apply() {
    if (panel == null) return;
    HaxeBuildToolSettings settings = getSettings();
    boolean sdkChanged = !Objects.equals(panel.getSelectedSdkName(), settings.getSdkName());

    boolean serverConfigChanged = sdkChanged
      || panel.isServerEnabled() != settings.isCompilationServerEnabled()
      || panel.getServerPort() != settings.getCompilationServerPort()
      || !panel.getServerArguments().equals(settings.getCompilationServerArguments());

    boolean haxelibChanged = !panel.getHaxelibPath().equals(settings.getHaxelibPath());
    settings.setSdkName(panel.getSelectedSdkName());
    if (sdkChanged) {
      // the default SDK is only real once it reaches the module entities -
      // resolution reads the project model, not this settings page
      applyDefaultSdkToModules();
    }
    settings.setHaxelibPath(panel.getHaxelibPath());
    if (sdkChanged || haxelibChanged) {
      // library classpaths come from the haxelib the SDK and the override resolve to
      HaxeLibrarySync.sync(project, null);
    }
    settings.setNekoPath(panel.getNekoPath());
    settings.setHashlinkPath(panel.getHashlinkPath());
    settings.setNodePath(panel.getNodePath());
    settings.setFlashPlayerPath(panel.getFlashPlayerPath());
    settings.setFlexSdkName(panel.getFlexSdkName());

    settings.setCompilationServerEnabled(panel.isServerEnabled());
    settings.setCompilationServerPort(panel.getServerPort());
    settings.setCompilationServerArguments(panel.getServerArguments());

    boolean liveTestReportingChanged = panel.isLiveTestReporting() != settings.isLiveTestReporting();
    settings.setLiveTestReporting(panel.isLiveTestReporting());
    if (liveTestReportingChanged) {
      // artifact-target test configurations persist their compile arguments in
      // the before-run step - resync, or the toggle only applies after a
      // configuration edit
      // TODO Consulo: test run configurations are not ported yet
      // HaxeTestRunConfigurations.resyncCompileSteps(project);
    }

    if (serverConfigChanged) {
      // these settings invalidate the running server; the next connected compile
      // restarts it. Unrelated edits (haxelib/neko/hashlink paths) keep the warm caches.
      HaxeCompilationServerManager.getInstance(project).stopAll();
      HaxeDisplayProcessManager.getInstance(project).stopAll();
    }
    // the tool window's rows and the define context derive from these settings
    HaxeBuildSettingsListener.publisher(project).compilerSettingsChanged();
  }

  /** Haxe modules without an Environment override follow the default SDK. */
  private void applyDefaultSdkToModules() {
    HaxeModuleSdkApplier applier = HaxeModuleSdkApplier.getInstance(project);
    HaxeEnvironmentStore environment = HaxeEnvironmentStore.getInstance(project);
    ReadAction.nonBlocking(() -> modulesFollowingDefaultSdk(environment))
      .inSmartMode(project)
      .finishOnUiThread(ModalityState.defaultModalityState(), names -> {
        for (String moduleName : names) {
          applier.applyAsync(moduleName, HaxeToolPathResolver.effectiveSdkName(project, moduleName));
        }
      })
      .submit(AppExecutorUtil.getAppExecutorService());
  }

  private List<String> modulesFollowingDefaultSdk(HaxeEnvironmentStore environment) {
    List<String> names = new ArrayList<>();
    for (Module module : ModuleManager.getInstance(project).getModules()) {
      if (HaxeModuleDetection.isHaxeModule(module) && environment.getSdkName(module.getName()) == null) {
        names.add(module.getName());
      }
    }
    return names;
  }

  @Override
  public void reset() {
    if (panel == null) return;
    HaxeBuildToolSettings settings = getSettings();
    panel.reset(getHaxeSdkNames(), settings.getSdkName(), settings.getHaxelibPath());
    panel.resetRuntimeOverrides(settings.getNekoPath(),
                                settings.getHashlinkPath(),
                                settings.getNodePath(),
                                settings.getFlashPlayerPath(),
                                settings.getFlexSdkName());
    panel.resetServerFields(settings.isCompilationServerEnabled(),
                            settings.getCompilationServerPort(),
                            settings.getCompilationServerArguments());
    panel.resetLiveTestReporting(settings.isLiveTestReporting());
    updateInheritedDefaults();
  }

  @Override
  public void disposeUIResources() {
    if (validatorsDisposable != null) {
      Disposer.dispose(validatorsDisposable);
      validatorsDisposable = null;
    }
    panel = null;
  }

  private HaxeBuildToolSettings getSettings() {
    return HaxeBuildToolSettings.getInstance(project);
  }

  private static Set<String> getHaxeSdkNames() {
    Set<String> names = new LinkedHashSet<>();
    for (Sdk sdk : ProjectJdkTable.getInstance().getSdksOfType(HaxeSdkType.getInstance())) {
      names.add(sdk.getName());
    }
    return names;
  }
}
