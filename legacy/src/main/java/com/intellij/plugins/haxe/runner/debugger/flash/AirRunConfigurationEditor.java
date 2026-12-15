package com.intellij.plugins.haxe.runner.debugger.flash;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.config.sdk.ui.FlexSdkSelector;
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
import consulo.ui.style.ComponentColors;

/**
 * Editor for {@link AirRunConfiguration}: the application descriptor
 * and content root adl launches, the Flex/AIR SDK supplying adl, and the
 * pass-through option/argument lists.
 */
// Consulo: a run configuration fragment instead of upstream's SettingsEditor; the module
// selection comes from the platform's module fragment
public final class AirRunConfigurationEditor implements RunConfigurationFragment<AirRunConfiguration> {

  @Override
  public String getId() {
    return "haxeAirProgram";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("air.runner.configuration.name");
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
  public RunConfigurationFragmentEditor<AirRunConfiguration> createEditor(Project project, Disposable parent) {
    FileChooserTextBoxBuilder.Controller descriptorField = FileChooserTextBoxBuilder.create(project)
      .dialogTitle(HaxeDebuggerBundle.messageValue("air.runner.editor.descriptor.chooser"))
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor()
        .withFileFilter(file -> "xml".equalsIgnoreCase(file.getExtension())))
      .uiDisposable(parent)
      .build();
    FileChooserTextBoxBuilder.Controller contentRootField = FileChooserTextBoxBuilder.create(project)
      .dialogTitle(HaxeDebuggerBundle.messageValue("air.runner.editor.content.root.chooser"))
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFolderDescriptor())
      .uiDisposable(parent)
      .build();
    FlexSdkSelector flexSdkSelector = new FlexSdkSelector();
    TextBox adlOptionsField = TextBox.create();
    TextBox programParametersField = TextBox.create();

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("air.runner.editor.descriptor"), descriptorField.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("air.runner.editor.content.root"), contentRootField.getComponent());
        Label hint = Label.create(HaxeDebuggerBundle.messageValue("air.runner.editor.content.root.hint"));
        hint.setForegroundColor(ComponentColors.DISABLED_TEXT);
        layout.addUnlabeled(hint);
        layout.addLabeled(HaxeDebuggerBundle.messageValue("air.runner.editor.flex.sdk"), flexSdkSelector.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("air.runner.editor.adl.options"), adlOptionsField);
        layout.addLabeled(HaxeDebuggerBundle.messageValue("air.runner.editor.program.parameters"), programParametersField);
      }

      @RequiredUIAccess
      @Override
      public void reset(AirRunConfiguration configuration) {
        descriptorField.setValue(configuration.getDescriptorPath());
        contentRootField.setValue(configuration.getContentRootPath());
        flexSdkSelector.setSelectedName(configuration.getFlexSdkName());
        adlOptionsField.setValue(configuration.getAdlOptions());
        programParametersField.setValue(configuration.getProgramParameters());
      }

      @RequiredUIAccess
      @Override
      public void apply(AirRunConfiguration configuration) {
        configuration.setDescriptorPath(descriptorField.getValue().trim());
        configuration.setContentRootPath(contentRootField.getValue().trim());
        configuration.setFlexSdkName(flexSdkSelector.getSelectedName());
        configuration.setAdlOptions(adlOptionsField.getValueOrError().trim());
        configuration.setProgramParameters(programParametersField.getValueOrError().trim());
      }
    };
  }
}
