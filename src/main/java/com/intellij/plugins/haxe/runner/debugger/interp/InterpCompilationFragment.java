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
package com.intellij.plugins.haxe.runner.debugger.interp;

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
import consulo.ui.Label;
import consulo.ui.style.ComponentColors;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * The interpreter configuration's settings: the compiler arguments, the
 * working directory and whether to run as interpreter. The module comes from
 * the platform's module fragment.
 * <p>
 * Consulo: a run configuration fragment instead of upstream's settings form.
 */
public class InterpCompilationFragment implements RunConfigurationFragment<InterpRunConfiguration> {
  @Override
  public String getId() {
    return "haxeInterpCompilation";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("interp.runner.configuration.name");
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
  public RunConfigurationFragmentEditor<InterpRunConfiguration> createEditor(Project project, Disposable parent) {
    TextBox argumentsField = TextBox.create();
    FileChooserTextBoxBuilder.Controller workingDirectoryField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFolderDescriptor())
      .uiDisposable(parent)
      .build();
    CheckBox interpretCheckBox = CheckBox.create(HaxeDebuggerBundle.messageValue("interp.runner.editor.interpret"));
    Label hint = Label.create(HaxeDebuggerBundle.messageValue("interp.runner.editor.hint"));
    hint.setForegroundColor(ComponentColors.DISABLED_TEXT);

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("interp.runner.editor.arguments"), argumentsField);
        layout.addLabeled(HaxeDebuggerBundle.messageValue("interp.runner.editor.working.directory"),
                          workingDirectoryField.getComponent());
        layout.addUnlabeled(interpretCheckBox);
        layout.addBottom(hint);
      }

      @RequiredUIAccess
      @Override
      public void reset(InterpRunConfiguration configuration) {
        argumentsField.setValue(configuration.getCompilerArguments());
        workingDirectoryField.setValue(configuration.getWorkingDirectory());
        interpretCheckBox.setValue(configuration.isRunAsInterpreter());
      }

      @RequiredUIAccess
      @Override
      public void apply(InterpRunConfiguration configuration) {
        configuration.setCompilerArguments(argumentsField.getValue());
        configuration.setWorkingDirectory(workingDirectoryField.getValue());
        configuration.setRunAsInterpreter(interpretCheckBox.getValueOrError());
      }
    };
  }
}
