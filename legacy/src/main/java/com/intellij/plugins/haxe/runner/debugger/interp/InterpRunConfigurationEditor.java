package com.intellij.plugins.haxe.runner.debugger.interp;

import consulo.module.ui.awt.ModulesComboBox;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.execution.configuration.ui.SettingsEditor;
import consulo.project.Project;
import consulo.ui.ex.awt.TextFieldWithBrowseButton;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.util.ui.HaxePathFieldChoosers;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.ui.ex.awt.JBLabel;
import consulo.ui.ex.awt.JBTextField;
import consulo.ui.ex.awt.UIUtil;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Settings UI for the eval (haxe --interp) run configuration: module,
 * compiler arguments, working directory, and whether to run as an
 * interpreter.
 *
 * The layout lives in the matching .form (labels bind their bundle keys
 * there); this class owns the chooser wiring and the reset/apply mapping.
 */
public class InterpRunConfigurationEditor extends SettingsEditor<InterpRunConfiguration> {
  private JPanel panel;
  private ModulesComboBox moduleCombo;
  private JBTextField compilerArgumentsField;
  private TextFieldWithBrowseButton workingDirectoryField;
  private JBCheckBox interpretCheckBox;
  private JBLabel hintLabel;

  private final Project project;

  public InterpRunConfigurationEditor(Project project) {
    this.project = project;
    HaxePathFieldChoosers.browseInto(project, workingDirectoryField, FileChooserDescriptorFactory.singleDir());
    hintLabel.setComponentStyle(UIUtil.ComponentStyle.SMALL);
    hintLabel.setForeground(UIUtil.getContextHelpForeground());
  }

  @Override
  protected void resetEditorFrom(InterpRunConfiguration configuration) {
    moduleCombo.fillModules(project);
    moduleCombo.setSelectedModule(configuration.getConfigurationModule().getModule());
    compilerArgumentsField.setText(configuration.getCompilerArguments());
    workingDirectoryField.setText(FileUtil.toSystemDependentName(configuration.getWorkingDirectory()));
    interpretCheckBox.setSelected(configuration.isRunAsInterpreter());
  }

  @Override
  protected void applyEditorTo(InterpRunConfiguration configuration) {
    configuration.setModule(moduleCombo.getSelectedModule());
    configuration.setCompilerArguments(compilerArgumentsField.getText().trim());
    configuration.setWorkingDirectory(FileUtil.toSystemIndependentName(workingDirectoryField.getText().trim()));
    configuration.setRunAsInterpreter(interpretCheckBox.isSelected());
  }

  @Override
  protected JComponent createEditor() {
    return panel;
  }
}
