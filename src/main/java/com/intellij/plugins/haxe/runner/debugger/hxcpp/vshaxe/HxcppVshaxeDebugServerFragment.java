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
package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.disposer.Disposable;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * The vshaxe debug server's address: the host/port compiled into the
 * executable ({@code -D HXCPP_DEBUG_HOST}/{@code -D HXCPP_DEBUG_PORT}).
 * <p>
 * Consulo: the debug server rows of upstream's HxcppVshaxeRunConfigurationEditor.
 */
public class HxcppVshaxeDebugServerFragment implements RunConfigurationFragment<HxcppVshaxeRunConfiguration> {
  @Override
  public String getId() {
    return "haxeVshaxeDebugServer";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.debug.port");
  }

  @Override
  public boolean isRemovable() {
    return false;
  }

  @RequiredUIAccess
  @Override
  public RunConfigurationFragmentEditor<HxcppVshaxeRunConfiguration> createEditor(Project project, Disposable parent) {
    TextBox hostField = TextBox.create();
    TextBox portField = TextBox.create();

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.debug.host"), hostField);
        layout.addLabeled(HaxeDebuggerBundle.messageValue("hxcpp.runner.editor.debug.port"), portField);
      }

      @RequiredUIAccess
      @Override
      public void reset(HxcppVshaxeRunConfiguration configuration) {
        hostField.setValue(configuration.getDebugHost());
        portField.setValue(configuration.getDebugPort());
      }

      @RequiredUIAccess
      @Override
      public void apply(HxcppVshaxeRunConfiguration configuration) {
        configuration.setDebugHost(hostField.getValue());
        configuration.setDebugPort(portField.getValue());
      }
    };
  }
}
