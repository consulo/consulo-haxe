package com.intellij.plugins.haxe.runner.debugger.flash;

import consulo.module.ui.awt.ModulesComboBox;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.execution.configuration.ui.SettingsEditor;
import consulo.project.Project;
import consulo.ui.ex.awt.TextFieldWithBrowseButton;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.config.sdk.ui.FlexSdkSelector;
import consulo.ui.util.FormBuilder;
import javax.swing.JComponent;

/**
 * Editor for {@link FlashRunConfiguration}: module, the swf to launch, the
 * Flex SDK driving the debugger and the player executable used by plain Run.
 */
public final class FlashRunConfigurationEditor extends SettingsEditor<FlashRunConfiguration> {

  private final ModulesComboBox moduleCombo = new ModulesComboBox();
  private final TextFieldWithBrowseButton swfField = new TextFieldWithBrowseButton();
  private final FlexSdkSelector flexSdkSelector = new FlexSdkSelector();
  private final TextFieldWithBrowseButton playerField = new TextFieldWithBrowseButton();

  public FlashRunConfigurationEditor(Project project) {
    FileChooserDescriptor swfDescriptor = FileChooserDescriptorFactory.singleFile()
      .withTitle(HaxeDebuggerBundle.message("flash.runner.editor.swf.chooser"))
      .withFileFilter(file -> "swf".equalsIgnoreCase(StringUtil.notNullize(file.getExtension())));
    swfField.addBrowseFolderListener(project, swfDescriptor);
    playerField.addBrowseFolderListener(project, FileChooserDescriptorFactory.singleFile()
      .withTitle(HaxeDebuggerBundle.message("flash.runner.editor.player.chooser")));
  }

  @Override
  protected void resetEditorFrom(FlashRunConfiguration configuration) {
    moduleCombo.fillModules(configuration.getProject());
    moduleCombo.setSelectedModule(configuration.getConfigurationModule().getModule());
    swfField.setText(configuration.getSwfFilePath());
    playerField.setText(configuration.getFlashPlayerPath());
    flexSdkSelector.setSelectedName(configuration.getFlexSdkName());
  }

  @Override
  protected void applyEditorTo(FlashRunConfiguration configuration) {
    configuration.setModule(moduleCombo.getSelectedModule());
    configuration.setSwfFilePath(swfField.getText().trim());
    configuration.setFlexSdkName(flexSdkSelector.getSelectedName());
    configuration.setFlashPlayerPath(playerField.getText().trim());
  }

  @Override
  protected JComponent createEditor() {
    return FormBuilder.createFormBuilder()
      .addLabeledComponent(HaxeDebuggerBundle.message("flash.runner.editor.module"), moduleCombo)
      .addLabeledComponent(HaxeDebuggerBundle.message("flash.runner.editor.swf"), swfField)
      .addLabeledComponent(HaxeDebuggerBundle.message("flash.runner.editor.flex.sdk"), flexSdkSelector.getComponent())
      .addLabeledComponent(HaxeDebuggerBundle.message("flash.runner.editor.player"), playerField)
      .getPanel();
  }
}
