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
package com.intellij.plugins.haxe.runner.debugger.dap.ide;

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
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * The settings of a configuration that runs a built executable: the
 * executable, its working directory and its program arguments. The module
 * comes from the platform's module fragment.
 * <p>
 * Consulo: a run configuration fragment instead of upstream's settings forms.
 */
public class DapExecutableFragment implements RunConfigurationFragment<DapExecutableRunConfigurationBase> {
  private final LocalizeValue myExecutableHint;

  public DapExecutableFragment() {
    this(LocalizeValue.empty());
  }

  /** @param executableHint secondary text under the executable field (upstream's executable hint label) */
  public DapExecutableFragment(LocalizeValue executableHint) {
    myExecutableHint = executableHint;
  }

  @Override
  public String getId() {
    return "haxeExecutable";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.executable");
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
  public RunConfigurationFragmentEditor<DapExecutableRunConfigurationBase> createEditor(Project project, Disposable parent) {
    FileChooserTextBoxBuilder.Controller executableField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor())
      .uiDisposable(parent)
      .build();
    FileChooserTextBoxBuilder.Controller workingDirectoryField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFolderDescriptor())
      .uiDisposable(parent)
      .build();
    TextBox argumentsField = TextBox.create();

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.executable"), executableField.getComponent());
        if (myExecutableHint.isNotEmpty()) {
          layout.addUnlabeled(Label.create(myExecutableHint));
        }
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.working.directory"),
                          workingDirectoryField.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.program.arguments"), argumentsField);
      }

      @RequiredUIAccess
      @Override
      public void reset(DapExecutableRunConfigurationBase configuration) {
        executableField.setValue(configuration.getExecutablePath());
        workingDirectoryField.setValue(configuration.getWorkingDirectory());
        argumentsField.setValue(configuration.getProgramArguments());
      }

      @RequiredUIAccess
      @Override
      public void apply(DapExecutableRunConfigurationBase configuration) {
        configuration.setExecutablePath(executableField.getValue());
        configuration.setWorkingDirectory(workingDirectoryField.getValue());
        configuration.setProgramArguments(argumentsField.getValue());
      }
    };
  }
}
