package com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij;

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
 * Settings UI for an HXCPP (IntelliJ debug server) run configuration: only
 * the shared executable fields. Deliberately minimal — the debug connection
 * is fully automatic (ephemeral port via env vars), so there is nothing
 * network-ish to configure.
 *
 * The layout lives in the matching .form (labels bind their bundle keys
 * there); the shared reset/apply comes from the base editor.
 */
public class HxcppIntellijRunConfigurationEditor
  extends DapExecutableRunConfigurationEditorBase<HxcppIntellijRunConfiguration> {

  private JPanel panel;
  private ModulesComboBox moduleCombo;
  private TextFieldWithBrowseButton executableField;
  private TextFieldWithBrowseButton workingDirectoryField;
  private JTextPane workingDirectoryHintArea;
  private JBTextField programArgumentsField;
  private JTextPane debugHintArea;
  private JBLabel serverLibStatusLabel;
  private ActionLink installServerLibLink;

  private final HaxelibStatusRow serverLibRow;

  public HxcppIntellijRunConfigurationEditor(Project project) {
    super(project);
    wireCommonChoosers();
    HaxeDialogHints.style(workingDirectoryHintArea);
    HaxeDialogHints.style(debugHintArea);
    serverLibRow = new HaxelibStatusRow(project, HaxeDebugAdditions.HXCPP_DEBUG_SERVER_LIB,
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
  protected void resetEditorFrom(HxcppIntellijRunConfiguration configuration) {
    resetCommon(configuration);
    serverLibRow.refresh();
  }

  @Override
  protected void applyEditorTo(HxcppIntellijRunConfiguration configuration) {
    applyCommon(configuration);
  }

  @Override
  protected JComponent createEditor() {
    return panel;
  }
}
