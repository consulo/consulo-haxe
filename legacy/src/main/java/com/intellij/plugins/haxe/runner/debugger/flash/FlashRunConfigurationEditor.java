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
import consulo.ui.annotation.RequiredUIAccess;

/**
 * Editor for {@link FlashRunConfiguration}: the swf to launch, the
 * Flex SDK driving the debugger and the player executable used by plain Run.
 */
// Consulo: a run configuration fragment instead of upstream's SettingsEditor; the module
// selection comes from the platform's module fragment
public final class FlashRunConfigurationEditor implements RunConfigurationFragment<FlashRunConfiguration> {

  @Override
  public String getId() {
    return "haxeFlashProgram";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("flash.runner.configuration.name");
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
  public RunConfigurationFragmentEditor<FlashRunConfiguration> createEditor(Project project, Disposable parent) {
    FileChooserTextBoxBuilder.Controller swfField = FileChooserTextBoxBuilder.create(project)
      .dialogTitle(HaxeDebuggerBundle.messageValue("flash.runner.editor.swf.chooser"))
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor()
        .withFileFilter(file -> "swf".equalsIgnoreCase(file.getExtension())))
      .uiDisposable(parent)
      .build();
    FlexSdkSelector flexSdkSelector = new FlexSdkSelector();
    FileChooserTextBoxBuilder.Controller playerField = FileChooserTextBoxBuilder.create(project)
      .dialogTitle(HaxeDebuggerBundle.messageValue("flash.runner.editor.player.chooser"))
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor())
      .uiDisposable(parent)
      .build();

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("flash.runner.editor.swf"), swfField.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("flash.runner.editor.flex.sdk"), flexSdkSelector.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("flash.runner.editor.player"), playerField.getComponent());
      }

      @RequiredUIAccess
      @Override
      public void reset(FlashRunConfiguration configuration) {
        swfField.setValue(configuration.getSwfFilePath());
        playerField.setValue(configuration.getFlashPlayerPath());
        flexSdkSelector.setSelectedName(configuration.getFlexSdkName());
      }

      @RequiredUIAccess
      @Override
      public void apply(FlashRunConfiguration configuration) {
        configuration.setSwfFilePath(swfField.getValue().trim());
        configuration.setFlexSdkName(flexSdkSelector.getSelectedName());
        configuration.setFlashPlayerPath(playerField.getValue().trim());
      }
    };
  }
}
