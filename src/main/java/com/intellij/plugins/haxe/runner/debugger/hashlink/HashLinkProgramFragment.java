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
package com.intellij.plugins.haxe.runner.debugger.hashlink;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.disposer.Disposable;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.execution.configuration.fragment.StandardRunConfigurationFragmentOrder;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * The HashLink configuration's own settings: program (.hl / hlboot.dat),
 * working directory and an optional custom hl binary. The module comes from
 * the platform's module fragment.
 * <p>
 * Consulo: a run configuration fragment instead of upstream's settings form.
 */
public class HashLinkProgramFragment implements RunConfigurationFragment<HashLinkRunConfiguration> {
  @Override
  public String getId() {
    return "hashlinkProgram";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("hashlink.runner.configuration.name");
  }

  @Override
  public int getOrder() {
    return StandardRunConfigurationFragmentOrder.FIRST;
  }

  @Override
  public boolean isRemovable() {
    return false;
  }

  @RequiredUIAccess
  @Override
  public RunConfigurationFragmentEditor<HashLinkRunConfiguration> createEditor(Project project, Disposable parent) {
    FileChooserTextBoxBuilder.Controller programField = FileChooserTextBoxBuilder.create(project)
      .dialogTitle(HaxeDebuggerBundle.messageValue("hashlink.runner.editor.file.filter"))
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor())
      .uiDisposable(parent)
      .build();
    FileChooserTextBoxBuilder.Controller workingDirectoryField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFolderDescriptor())
      .uiDisposable(parent)
      .build();
    CheckBox useCustomHlCheckBox = CheckBox.create(HaxeDebuggerBundle.messageValue("hashlink.runner.editor.use.custom.hl"));
    FileChooserTextBoxBuilder.Controller customHlField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor())
      .uiDisposable(parent)
      .build();
    useCustomHlCheckBox.addValueListener(event -> customHlField.getComponent().setEnabled(event.getValue()));

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hashlink.runner.editor.hl.file"), programField.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hashlink.runner.editor.working.directory"),
                          workingDirectoryField.getComponent());
        layout.addUnlabeled(useCustomHlCheckBox);
        layout.addUnlabeled(customHlField.getComponent());
      }

      @RequiredUIAccess
      @Override
      public void reset(HashLinkRunConfiguration configuration) {
        programField.setValue(configuration.getHlFilePath());
        workingDirectoryField.setValue(configuration.getWorkingDirectory());
        useCustomHlCheckBox.setValue(configuration.isUseCustomHlBinary());
        customHlField.setValue(configuration.getCustomHlBinaryPath());
        customHlField.getComponent().setEnabled(configuration.isUseCustomHlBinary());
      }

      @RequiredUIAccess
      @Override
      public void apply(HashLinkRunConfiguration configuration) {
        configuration.setHlFilePath(programField.getValue());
        configuration.setWorkingDirectory(workingDirectoryField.getValue());
        configuration.setUseCustomHlBinary(useCustomHlCheckBox.getValueOrError());
        configuration.setCustomHlBinaryPath(customHlField.getValue());
      }
    };
  }
}
