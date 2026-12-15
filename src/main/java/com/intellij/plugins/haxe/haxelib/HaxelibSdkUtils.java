/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017 Eric Bishton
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
package com.intellij.plugins.haxe.haxelib;

import consulo.application.ApplicationManager;
import consulo.module.Module;
import consulo.project.Project;
import consulo.content.bundle.Sdk;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.ProjectRootManager;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkData;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkType;

import lombok.CustomLog;

import java.nio.file.Files;
import consulo.platform.Platform;
import java.nio.file.Path;
import consulo.language.util.ModuleUtilCore;
import consulo.haxe.module.extension.HaxeModuleExtension;
import consulo.content.bundle.SdkTable;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkUtil;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;

/**
 * Static interface for SDK utility functions.
 */
@CustomLog
public class HaxelibSdkUtils {

  // TODO: Move these routines into HaxeSdkUtil and kill this class.

  /**
   * An SDK that can be used/returned when project lookup fails.
   */
  private static  Sdk defaultSDK;
  private static void tryToSetDefaultSdk() {
    if (defaultSDK == null) {
      HaxeSdkType sdkType = HaxeSdkType.getInstance();
      String path = HaxeSdkUtil.suggestHomePath();
      if (path != null) {
        defaultSDK = SdkTable.getInstance().createSdk(Path.of(path), sdkType.suggestSdkName(Platform.current(), null, Path.of(path)), sdkType);
      } else {
        defaultSDK = SdkTable.getInstance().createSdk("Haxe SDK not found", sdkType);
      }
      ApplicationManager.getApplication().invokeLater(() -> {
        sdkType.setupSdkPaths(defaultSDK);
      });
    }
  }
  static boolean myDefaultSdkErrorHasBeenLogged = false;

  // Static interface only.
  private HaxelibSdkUtils() {}

  /**
   * Look up the actual SDK in use by a module.  The SDK may be specified by
   * the module, or it may be inherited from the Project.  Either way, the
   * correct SDK will be returned.
   *
   * @param module - the module to check
   * @return the SDK instance, or DefaultSDK if the name of the selected SDK does not correspond
   * to any existing SDK instance.
   */
  public static Sdk lookupSdk(Module module) {
    // Consulo: the module SDK belongs to the Haxe module extension
    Sdk sdk = ModuleUtilCore.getSdk(module, HaxeModuleExtension.class);
    if (null == sdk) {
      sdk = getDefaultSDK(HaxeBundle.message("haxe.haxelib.invalid.sdk.for.module", module.getName()));
    }
    return sdk;
  }

  /**
   * Lookup the project's SDK.
   *
   * @param project to look up the SDK for.
   * @return the SDK instance, or DefaultSDK if the name of the selected SDK does not correspond
   * to any existing SDK instance.
   */
  public static Sdk lookupSdk(Project project) {
    // Consulo: there is no project SDK - use the SDK of the first Haxe module
    Sdk sdk = null;
    for (Module module : HaxeModuleType.getHaxeModules(project)) {
      sdk = ModuleUtilCore.getSdk(module, HaxeModuleExtension.class);
      if (sdk != null) break;
    }
    if (null == sdk) {
      sdk = getDefaultSDK(HaxeBundle.message("haxe.haxelib.invalid.sdk.for.project", project.getName()));
    }
    return sdk;
  }
  public static boolean isValidHaxeSdk(Sdk haxeSdk) {
    HaxeSdkData data = (HaxeSdkData)haxeSdk.getSdkAdditionalData();
    if(data == null) return false;
    if(!Files.exists(Path.of(data.getHomePath()))) return false;
    return Files.exists(Path.of(data.getHaxelibPath()));
  }


  public static Sdk getDefaultSDK(String errorMessage) {
    if (null != errorMessage) {
      // We can argue whether this is just a warning, because we "fix" the
      // problem.  However, an error pops out on the user log, so that they
      // can take action.
      // We only log one error, as only one gets displayed to the user via
      // the UI anyway, and it floods the logs.
      if (!myDefaultSdkErrorHasBeenLogged) {
        log.warn(errorMessage);
        myDefaultSdkErrorHasBeenLogged = true;
      }
    }
    tryToSetDefaultSdk();
    return defaultSDK;
  }

}
