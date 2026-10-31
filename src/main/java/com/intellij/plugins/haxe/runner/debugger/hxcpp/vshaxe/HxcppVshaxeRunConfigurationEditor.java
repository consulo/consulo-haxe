package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import consulo.module.ui.awt.ModulesComboBox;
import consulo.project.Project;
import consulo.ui.ex.awt.TextFieldWithBrowseButton;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationEditorBase;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.HaxelibStatusRow;
import com.intellij.plugins.haxe.util.ui.HaxeDialogHints;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions;
import com.intellij.ui.components.ActionLink;
import consulo.ui.ex.awt.JBLabel;
import consulo.ui.ex.awt.JBTextField;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextPane;

/**
 * Settings UI for an HXCPP (vshaxe debug server) run configuration: the
 * shared executable fields plus the debug host/port (prefilled with the
 * protocol defaults; only relevant when the build overrides
 * HXCPP_DEBUG_HOST/HXCPP_DEBUG_PORT).
 *
 * The layout lives in the matching .form (labels bind their bundle keys
 * there); the shared reset/apply comes from the base editor.
 */
public class HxcppVshaxeRunConfigurationEditor
  extends DapExecutableRunConfigurationEditorBase<HxcppVshaxeRunConfiguration> {

  private JPanel panel;
  private ModulesComboBox moduleCombo;
  private TextFieldWithBrowseButton executableField;
  private TextFieldWithBrowseButton workingDirectoryField;
  private JBTextField programArgumentsField;
  private JBTextField debugHostField;
  private JBTextField debugPortField;
  private JTextPane debugHintArea;
  private JBLabel serverLibStatusLabel;
  private ActionLink installServerLibLink;

  private final HaxelibStatusRow serverLibRow;

  public HxcppVshaxeRunConfigurationEditor(Project project) {
    super(project);
    wireCommonChoosers();
    debugHostField.setText(HxcppVshaxeRunConfiguration.DEFAULT_DEBUG_HOST);
    debugPortField.setText(Integer.toString(HxcppVshaxeRunConfiguration.DEFAULT_DEBUG_PORT));
    HaxeDialogHints.style(debugHintArea);
    serverLibRow = new HaxelibStatusRow(project, HaxeDebugAdditions.VSHAXE_DEBUG_SERVER_LIB,
                                        serverLibStatusLabel, installServerLibLink);
  }

  @Override
  protected ModulesComboBox moduleCombo() {
    return moduleCombo;
  }

  @Override
  protected TextFieldWithBrowseButton executableField() {
    return executableField;
  }

  @Override
  protected TextFieldWithBrowseButton workingDirectoryField() {
    return workingDirectoryField;
  }

  @Override
  protected JBTextField programArgumentsField() {
    return programArgumentsField;
  }

  @Override
  protected void resetEditorFrom(HxcppVshaxeRunConfiguration configuration) {
    resetCommon(configuration);
    debugHostField.setText(configuration.getDebugHost());
    debugPortField.setText(configuration.getDebugPort());
    serverLibRow.refresh();
  }

  @Override
  protected void applyEditorTo(HxcppVshaxeRunConfiguration configuration) {
    applyCommon(configuration);
    configuration.setDebugHost(debugHostField.getText());
    configuration.setDebugPort(debugPortField.getText());
  }

  @Override
  protected JComponent createEditor() {
    return panel;
  }
}
