package com.intellij.plugins.haxe.ide.formatter.hxformat;

import com.intellij.plugins.haxe.HaxeCodeStyleBundle;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeOptionsPreviewPanelBase;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.ui.ex.awt.JBLabel;
import consulo.ui.ex.awt.FormBuilder;
import consulo.ui.ex.awt.UIUtil;
import org.jspecify.annotations.Nullable;

import javax.swing.JPanel;
import consulo.localize.LocalizeValue;

/**
 * The hxformat tab: whether a project's own hxformat.json overrides the
 * scheme's Haxe formatting per file (see {@link HxformatSettingsModifier}).
 * The tab has no preview, so nothing watches its toggle.
 */
public class HxformatCodeStylePanel extends HaxeOptionsPreviewPanelBase {

  private final JBCheckBox useProjectConfig =
    new JBCheckBox(HaxeCodeStyleBundle.message("hxformat.panel.use.project.config"));

  public HxformatCodeStylePanel(CodeStyleSettings settings) {
    super(settings);
    JBLabel description = new JBLabel(HaxeCodeStyleBundle.message("hxformat.panel.description"));
    description.setComponentStyle(UIUtil.ComponentStyle.SMALL);
    description.setForeground(UIUtil.getContextHelpForeground());
    JPanel form = FormBuilder.createFormBuilder()
      .addComponent(useProjectConfig)
      .addComponent(description)
      .getPanel();
    initPanel(form);
  }

  @Override
  public LocalizeValue getTabTitle() {
    return HaxeCodeStyleBundle.messageValue("hxformat.panel.tab.title");
  }

  @Override
  public void apply(CodeStyleSettings settings) {
    haxeSettings(settings).USE_PROJECT_HXFORMAT = useProjectConfig.isSelected();
  }

  @Override
  public boolean isModified(CodeStyleSettings settings) {
    return haxeSettings(settings).USE_PROJECT_HXFORMAT != useProjectConfig.isSelected();
  }

  @Override
  protected void resetImpl(CodeStyleSettings settings) {
    useProjectConfig.setSelected(haxeSettings(settings).USE_PROJECT_HXFORMAT);
  }

  @Override
  protected @Nullable String getPreviewText() {
    return null;
  }
}
