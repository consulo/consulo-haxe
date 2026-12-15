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

/*
 * Copyright 2013-2026 consulo.io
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

package com.intellij.plugins.haxe.config.sdk;

import consulo.disposer.Disposable;
import consulo.application.ApplicationManager;
import consulo.application.ReadAction;
import consulo.configurable.ConfigurationException;
import consulo.content.bundle.AdditionalDataConfigurable;
import consulo.content.bundle.Sdk;
import consulo.content.bundle.SdkModificator;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.config.sdk.ui.HaxeAdditionalConfigurablePanel;
import com.intellij.plugins.haxe.util.HaxeSdkUtilBase;
import com.intellij.plugins.haxe.v2.buildtools.HaxeRuntimeTool;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.application.Application;
import consulo.application.concurrent.coroutine.DisposableCoroutineScope;
import consulo.util.concurrent.coroutine.Coroutine;
import consulo.util.concurrent.coroutine.step.CodeExecution;
import consulo.ui.UIAction;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * @author: Fedor.Korotkov
 */
public class HaxeAdditionalConfigurable implements AdditionalDataConfigurable {
  // Consulo: the panel needs the UI disposable, so it is created in createUIComponent
  private @Nullable HaxeAdditionalConfigurablePanel myHaxeAdditionalConfigurablePanel;
  private @Nullable Disposable myUiDisposable;
  private Sdk mySdk;

  public HaxeAdditionalConfigurable() {
  }

  @Override
  public void setSdk(Sdk sdk) {
    mySdk = sdk;
  }

  @RequiredUIAccess
  @Override
  public Component createUIComponent(Disposable parentDisposable) {
    myUiDisposable = parentDisposable;
    myHaxeAdditionalConfigurablePanel = new HaxeAdditionalConfigurablePanel(parentDisposable);
    return myHaxeAdditionalConfigurablePanel.getPanel();
  }

  @RequiredUIAccess
  @Override
  public boolean isModified() {
    if (myHaxeAdditionalConfigurablePanel == null) return false;
    final HaxeSdkData haxeSdkData = getHaxeSdkData();
    return haxeSdkData == null ||
           !myHaxeAdditionalConfigurablePanel.getNekoBinPath().equals(haxeSdkData.getNekoBinPath()) ||
           !myHaxeAdditionalConfigurablePanel.getHlBinPath().equals(haxeSdkData.getHlBinPath()) ||
           !myHaxeAdditionalConfigurablePanel.getHaxelibPath().equals(haxeSdkData.getHaxelibPath()) ||
           !myHaxeAdditionalConfigurablePanel.getNodeBinPath().equals(haxeSdkData.getNodeBinPath()) ||
           !myHaxeAdditionalConfigurablePanel.getFlashPlayerPath().equals(haxeSdkData.getFlashPlayerPath()) ||
           !myHaxeAdditionalConfigurablePanel.getFlexSdkName().equals(haxeSdkData.getFlexSdkName()) ||
           myHaxeAdditionalConfigurablePanel.getRemoveCompletionDuplicatesFlag() ^ haxeSdkData.getRemoveCompletionDuplicatesFlag();
  }

  @RequiredUIAccess
  @Override
  public void apply() throws ConfigurationException {
    if (myHaxeAdditionalConfigurablePanel == null) return;
    final HaxeSdkData haxeSdkData = getHaxeSdkData();
    // An SDK entry can lack HaxeSdkData (created by an old plugin version, or a
    // deferred setup write that never ran). Returning here would silently drop
    // everything typed in this panel, with no way to ever configure the SDK
    // short of deleting and recreating it — so create the data instead.
    final HaxeSdkData newData = haxeSdkData != null
                                ? new HaxeSdkData(haxeSdkData.getHomePath(), haxeSdkData.getVersion())
                                : new HaxeSdkData(mySdk.getHomePath(), mySdk.getVersionString());

    newData.setNekoBinPath(FileUtil.toSystemIndependentName(myHaxeAdditionalConfigurablePanel.getNekoBinPath()));
    newData.setHlBinPath(FileUtil.toSystemIndependentName(myHaxeAdditionalConfigurablePanel.getHlBinPath()));
    newData.setHaxelibPath(FileUtil.toSystemIndependentName(myHaxeAdditionalConfigurablePanel.getHaxelibPath()));
    newData.setNodeBinPath(FileUtil.toSystemIndependentName(myHaxeAdditionalConfigurablePanel.getNodeBinPath()));
    newData.setFlashPlayerPath(FileUtil.toSystemIndependentName(myHaxeAdditionalConfigurablePanel.getFlashPlayerPath()));
    newData.setFlexSdkName(myHaxeAdditionalConfigurablePanel.getFlexSdkName());
    newData.setRemoveCompletionDuplicatesFlag(myHaxeAdditionalConfigurablePanel.getRemoveCompletionDuplicatesFlag());

    final SdkModificator modificator = mySdk.getSdkModificator();
    modificator.setSdkAdditionalData(newData);
    ApplicationManager.getApplication().runWriteAction(new Runnable() {
      public void run() {
        modificator.commitChanges();
      }
    });
  }

  @Nullable
  private HaxeSdkData getHaxeSdkData() {
    return mySdk.getSdkAdditionalData() instanceof HaxeSdkData ? (HaxeSdkData)mySdk.getSdkAdditionalData() : null;
  }

  @RequiredUIAccess
  @Override
  public void reset() {
    if (myHaxeAdditionalConfigurablePanel == null) return;
    updateInheritedDefaults();

    final HaxeSdkData haxeSdkData = getHaxeSdkData();
    if (haxeSdkData != null) {
      final String nekoBinPath = haxeSdkData.getNekoBinPath();
      myHaxeAdditionalConfigurablePanel.setNekoBinPath(toSystemDependentName(nekoBinPath));

      final String hlBinPath = haxeSdkData.getHlBinPath();
      myHaxeAdditionalConfigurablePanel.setHlBinPath(toSystemDependentName(hlBinPath));

      final String haxelibPath = haxeSdkData.getHaxelibPath();
      myHaxeAdditionalConfigurablePanel.setHaxelibPath(toSystemDependentName(haxelibPath));

      myHaxeAdditionalConfigurablePanel.setNodeBinPath(toSystemDependentName(haxeSdkData.getNodeBinPath()));
      myHaxeAdditionalConfigurablePanel.setFlashPlayerPath(toSystemDependentName(haxeSdkData.getFlashPlayerPath()));
      myHaxeAdditionalConfigurablePanel.setFlexSdkName(haxeSdkData.getFlexSdkName());

      final boolean bRemoveDuplicates = haxeSdkData.getRemoveCompletionDuplicatesFlag();
      myHaxeAdditionalConfigurablePanel.setRemoveCompletionDuplicatesFlag(bRemoveDuplicates);
    }
  }

  private static String toSystemDependentName(String nekoBinPath) {
    return FileUtil.toSystemDependentName(nekoBinPath == null ? "" : nekoBinPath);
  }

  /** The grayed haxelib/neko/hl/node defaults for a runtime field left empty. */
  private record InheritedDefaults(@Nullable String haxelib,
                                   @Nullable String neko,
                                   @Nullable String hl,
                                   @Nullable String node) {
  }

  // the defaults probe every PATH directory on disk - computed off the EDT,
  // or a slow/network PATH freezes the SDK editor on every reset
  private void updateInheritedDefaults() {
    String homePath = mySdk.getHomePath();
    if (myUiDisposable == null) return;
    // Consulo: background step + UI step instead of ReadAction.nonBlocking
    DisposableCoroutineScope.launchAsync(
      Application.get().coroutineContext(),
      myUiDisposable,
      () -> Coroutine
        .first(CodeExecution.<Object, InheritedDefaults>apply(ignored -> computeInheritedDefaults(homePath)))
        .then(UIAction.<InheritedDefaults, InheritedDefaults>apply(defaults -> {
          applyInheritedDefaults(defaults);
          return defaults;
        }))
    );
  }

  /** What the empty fields inherit: the haxelib bundled in the home, otherwise each runtime's own variables, then the PATH. */
  
  private static InheritedDefaults computeInheritedDefaults(@Nullable String homePath) {
    String bundledHaxelib = homePath != null ? HaxeSdkUtilBase.getHaxelibPathByFolderPath(homePath) : null;
    String haxelib = bundledHaxelib != null ? bundledHaxelib : environmentOrPathDefault(HaxeRuntimeTool.HAXELIB);
    return new InheritedDefaults(haxelib,
                                 environmentOrPathDefault(HaxeRuntimeTool.NEKO),
                                 environmentOrPathDefault(HaxeRuntimeTool.HASHLINK),
                                 environmentOrPathDefault(HaxeRuntimeTool.NODE));
  }

  @Nullable
  private static String environmentOrPathDefault(HaxeRuntimeTool tool) {
    return tool.fromEnvironmentOrPath(HaxeRuntimeTool.PROCESS_ENVIRONMENT);
  }

  @RequiredUIAccess
  private void applyInheritedDefaults(InheritedDefaults defaults) {
    if (myHaxeAdditionalConfigurablePanel == null) return;
    myHaxeAdditionalConfigurablePanel.setInheritedDefaults(defaults.haxelib(), defaults.neko(), defaults.hl(), defaults.node());
  }

  @RequiredUIAccess
  @Override
  public void disposeUIResources() {
    myHaxeAdditionalConfigurablePanel = null;
    myUiDisposable = null;
  }
}
