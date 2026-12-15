/*
 * Copyright 2018-2018 Ilya Malanin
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
package com.intellij.plugins.haxe.codeInsight.daemon;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.HaxeProjectBundle;
import com.intellij.plugins.haxe.util.HaxeEnvironmentVariables;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.content.base.BinariesOrderRootType;
import consulo.content.base.SourcesOrderRootType;
import consulo.content.bundle.Sdk;
import consulo.fileEditor.EditorNotificationBuilder;
import consulo.fileEditor.EditorNotificationProvider;
import consulo.fileEditor.FileEditor;
import consulo.haxe.module.extension.HaxeModuleExtension;
import consulo.ide.setting.ShowSettingsUtil;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.util.ModuleUtilCore;
import consulo.localize.LocalizeValue;
import consulo.module.Module;
import consulo.project.Project;
import consulo.project.localize.ProjectLocalize;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.intellij.plugins.haxe.codeInsight.daemon.SdkValidationResult.*;
import static com.intellij.plugins.haxe.model.HaxeStdTypesFileModel.STD_TYPES_HX;
import static com.intellij.plugins.haxe.util.HaxeEnvironmentVariables.HAXE_STD_PATH;

/**
 * Consulo: upstream extended the Java plugin's JavaProjectSdkSetupValidator (IntelliJ's ProjectSdkSetupValidator
 * banner). Here it is an EditorNotificationProvider with the same checks, against the SDK of the module's Haxe
 * extension (Consulo modules have no plain module/project SDK).
 */
@ExtensionImpl
public class HaxeProjectSdkSetupValidator implements EditorNotificationProvider {

  private final Project myProject;

  @Inject
  public HaxeProjectSdkSetupValidator(Project project) {
    myProject = project;
  }

  @Override
  public String getId() {
    return "haxe-sdk-setup-validator";
  }

  @Override
  @RequiredReadAction
  public @Nullable EditorNotificationBuilder buildNotification(VirtualFile file,
                                                               FileEditor fileEditor,
                                                               Supplier<EditorNotificationBuilder> builderFactory) {
    if (!isApplicableFor(myProject, file)) return null;
    LocalizeValue message = getErrorMessage(myProject, file);
    if (message == null) return null;

    EditorNotificationBuilder builder = builderFactory.get();
    builder.withText(message);
    Module module = ModuleUtilCore.findModuleForFile(file, myProject);
    if (module != null) {
      builder.withAction(ProjectLocalize.moduleSdkSetup(), e -> getFixHandler(myProject, module));
    }
    return builder;
  }

  @RequiredReadAction
  public boolean isApplicableFor(Project project, VirtualFile file) {
    final PsiFile psiFile = PsiManager.getInstance(project).findFile(file);
    return psiFile != null && psiFile.getLanguage().isKindOf(HaxeLanguage.INSTANCE);
  }

  @Nullable
  public LocalizeValue getErrorMessage(Project project, VirtualFile file) {
    SdkValidationResult result = validateSdk(project, file);
    if (result == null) return null;

    return switch (result) {
      // v2 never demands a Project SDK - mixed-language projects use one
      // SDK per module, configured here or in the tool window's Environment
      case MODULE_SDK_NOT_DEFINED, PROJECT_SDK_NOT_DEFINED -> HaxeProjectBundle.messageValue("module.haxe.sdk.not.configured");
      case NO_VALID_SDK_ROOTS_FOUND -> noValidRootMessage();
    };
  }

  /** With HAXE_STD_PATH set, the SDK's std folders come from the variable alone, so the message names it. */
  private static LocalizeValue noValidRootMessage() {
    String stdPathValue = HaxeEnvironmentVariables.value(HAXE_STD_PATH);
    return stdPathValue == null
           ? HaxeBundle.messageValue("sdk.roots.no.valid.root")
           : HaxeBundle.messageValue("sdk.roots.no.valid.root.std.path", stdPathValue);
  }

  /**
   * Validates what resolution ACTUALLY uses: the module's own SDK dependency
   * (the applier mirrors the v2 environment/settings choice into it). No
   * shortcut through the v2 stores here — a configured-but-unapplied SDK must
   * keep the banner visible, it means the resolve scope is really missing the
   * std roots.
   */
  private @Nullable SdkValidationResult validateSdk(Project project, VirtualFile file) {
    final Module module = ModuleUtilCore.findModuleForFile(file, project);
    if (module != null && !module.isDisposed()) {
      // Consulo: ModuleRootManager#getSdk / isSdkInherited -> the SDK of the module's Haxe extension
      final Sdk sdk = ModuleUtilCore.getSdk(module, HaxeModuleExtension.class);
      if (sdk == null) {
        return MODULE_SDK_NOT_DEFINED;
      }
      else {
        return validateSdkRoots(sdk);
      }
    }
    return null;
  }

  private @Nullable SdkValidationResult validateSdkRoots(Sdk sdk) {
    List<VirtualFile> roots = getDistinctRoots(sdk);
    return hasNoValidRoots(roots) ? NO_VALID_SDK_ROOTS_FOUND : null;
  }

  private List<VirtualFile> getDistinctRoots(Sdk sdk) {
    return getDistinctRootsStream(sdk).collect(Collectors.toList());
  }

  private Stream<VirtualFile> getDistinctRootsStream(Sdk sdk) {
    return Stream.concat(
      Arrays.stream(sdk.getRootProvider().getFiles(BinariesOrderRootType.ID)),
      Arrays.stream(sdk.getRootProvider().getFiles(SourcesOrderRootType.ID))
    ).distinct();
  }

  private boolean hasNoValidRoots(List<VirtualFile> roots) {
    return roots.stream().noneMatch(root -> root.findChild(STD_TYPES_HX) != null);
  }

  /**
   * Consulo: upstream opened IntelliJ's SdkPopupFactory popup and applied the pick through
   * HaxeModuleSdkApplier#chooseSdk; that popup does not exist here, so the module's settings open instead,
   * where the Haxe extension's SDK is chosen.
   */
  private void getFixHandler(Project project, Module module) {
    ShowSettingsUtil.getInstance().showProjectStructureDialog(project, s -> s.select(module, true));
  }
}

enum SdkValidationResult {
  PROJECT_SDK_NOT_DEFINED,
  MODULE_SDK_NOT_DEFINED,
  NO_VALID_SDK_ROOTS_FOUND
}
