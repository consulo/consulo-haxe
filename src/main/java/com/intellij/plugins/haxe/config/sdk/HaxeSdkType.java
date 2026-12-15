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

import consulo.application.ApplicationManager;
import consulo.application.WriteAction;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.content.bundle.AdditionalDataConfigurable;
import consulo.content.bundle.Sdk;
import consulo.content.bundle.SdkAdditionalData;
import consulo.content.bundle.SdkModel;
import consulo.content.bundle.SdkModificator;
import consulo.content.bundle.PlatformAwareSdkType;
import consulo.content.bundle.SdkType;
import consulo.platform.Platform;
import java.util.function.Consumer;
import consulo.application.Application;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import consulo.util.jdom.JDOMUtil;
import consulo.application.util.SystemInfo;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeCommonBundle;
import consulo.util.xml.serializer.XmlSerializer;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;
import consulo.content.bundle.SdkTable;
import consulo.content.base.SourcesOrderRootType;
import consulo.content.base.BinariesOrderRootType;
import consulo.content.base.DocumentationOrderRootType;

@ExtensionImpl
public class HaxeSdkType extends PlatformAwareSdkType {

  // Consulo: the id stays "HAXE_SDK" so SDKs configured with the earlier Consulo plugin keep working
  private static final Set<String> ourAllowedRootTypeIds = Set.of(BinariesOrderRootType.ID, SourcesOrderRootType.ID, DocumentationOrderRootType.ID);

  public HaxeSdkType() {
    super("HAXE_SDK", HaxeBundle.messageValue("haxe.sdk.name.presentable"), icons.HaxeIcons.HAXE_LOGO);
  }

  public static HaxeSdkType getInstance() {
    return Application.get().getExtensionPoint(SdkType.class).findExtensionOrFail(HaxeSdkType.class);
  }

  // Consulo: the toolkit is probed by running its compiler here - only the local machine is supported

  @Override
  public String suggestSdkName(Platform platform, @Nullable String currentSdkName, Path path) {
    return HaxeBundle.message("haxe.sdk.name.suggest", getVersionString(platform, path));
  }

  @Override
  public @Nullable String getVersionString(Platform platform, Path path) {
    if (platform != Platform.current()) {
      return null;
    }
    HaxeSdkData haxeSdkData = HaxeSdkUtil.testHaxeSdk(path.toString());
    return haxeSdkData != null ? haxeSdkData.getVersion() : null;
  }

  // Consulo: the toolkit found on this machine (HAXEPATH, HAXE_STD_PATH or the PATH compiler) is a predefined bundle
  @Override
  public boolean canCreatePredefinedSdks(Platform platform) {
    return platform == Platform.current();
  }

  @Override
  public void collectHomePaths(Platform platform, Consumer<Path> pathConsumer) {
    if (platform != Platform.current()) {
      return;
    }
    String homePath = HaxeSdkUtil.suggestHomePath();
    if (homePath != null) {
      pathConsumer.accept(Path.of(homePath));
    }
  }

  @Override
  public boolean isValidSdkHome(Platform platform, Path path) {
    return platform == Platform.current() && HaxeSdkUtil.testHaxeSdk(path.toString()) != null;
  }

  @Override
  public AdditionalDataConfigurable createAdditionalDataConfigurable(SdkModel sdkModel, SdkModificator sdkModificator) {
    return new HaxeAdditionalConfigurable();
  }

  @Override
  public boolean isRootTypeApplicable(String type) {
    return ourAllowedRootTypeIds.contains(type);
  }

  @Override
  public void setupSdkPaths(Sdk sdk) {
    SdkAdditionalData data = sdk.getSdkAdditionalData();
    if (data == null) {
      data = HaxeSdkUtil.testHaxeSdk(sdk.getHomePath());
    }
    super.setupSdkPaths(sdk);
    writeSdkData(sdk, data);
  }

  /**
   * Fills the SDK's data and std roots before setup returns: the SDK model
   * registers the SDK as soon as setup is done, and roots written after that
   * never reach the registered SDK. Only the commit takes the write lock.
   */
  private static void writeSdkData(Sdk sdk, @Nullable SdkAdditionalData data) {
    if (data == null) return;
    SdkModificator modificator = sdk.getSdkModificator();
    if (sdk.getSdkAdditionalData() == null) {
      modificator.setSdkAdditionalData(data);
    }
    HaxeSdkUtil.setupSdkPaths(sdk.getHomeDirectory(), modificator);
    WriteAction.runAndWait(modificator::commitChanges);
  }

  @Override
  public SdkAdditionalData loadAdditionalData(Sdk currentSdk, Element additional) {
    HaxeSdkData data = XmlSerializer.deserialize(additional, HaxeSdkData.class);
    if (!isWrittenInCurrentFormat(data, additional)) data.markStoredInOldFormat();
    return data;
  }

  @Override
  public void saveAdditionalData(SdkAdditionalData additionalData, Element additional) {
    if (additionalData instanceof HaxeSdkData) {
      XmlSerializer.serializeInto(additionalData, additional);
    }
  }

  // The platform compares the stored text with a fresh save on every save and
  // logs an error while they differ (a field added or removed since).
  private boolean isWrittenInCurrentFormat(HaxeSdkData data, Element stored) {
    Element current = new Element(stored.getName());
    saveAdditionalData(data, current);
    return JDOMUtil.writeParent(current, "\n").equals(JDOMUtil.writeParent(stored, "\n"));
  }

  @Override
  public FileChooserDescriptor getHomeChooserDescriptor(Platform platform) {
    FileChooserDescriptor result = super.getHomeChooserDescriptor(platform);
    if (platform.os().isMac()) {
      result.withShowHiddenFiles(true); // TODO: Test on a mac: converted for v15.
    }
    return result;
  }
}
