package com.intellij.plugins.haxe.ide.conditional.settings;

import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.configurable.Configurable;
import consulo.project.Project;
import consulo.project.ProjectManager;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.ui.JBIntSpinner;
import consulo.ui.ex.awt.FormBuilder;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

/**
 * Settings | Languages & Frameworks | Haxe | Conditional Compilation:
 * display of inactive branches.
 */
@ExtensionImpl
public class HaxeConditionalCompilationSettingsConfigurable implements Configurable {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public String getId() {
    return "settings.haxe.cc";
  }

  @Override
  public String getParentId() {
    return "settings.haxe";
  }


  private final JBIntSpinner dimIntensity =
    new JBIntSpinner(new HaxeConditionalCompilationSettings.State().dimIntensityPercent, 0, 100);

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.settings.cc.name");
  }

  @Override
  public @Nullable JComponent createComponent() {
    return FormBuilder.createFormBuilder()
      .addLabeledComponent(HaxeBundle.message("haxe.settings.cc.dim.intensity"), dimIntensity)
      .addComponentFillVertically(new JPanel(), 0)
      .getPanel();
  }

  @Override
  public boolean isModified() {
    return HaxeConditionalCompilationSettings.getInstance().getState().dimIntensityPercent != dimIntensity.getNumber();
  }

  @Override
  public void apply() {
    HaxeConditionalCompilationSettings.getInstance().getState().dimIntensityPercent = dimIntensity.getNumber();
    rehighlightOpenProjects();
  }

  /** Dim colors are computed at annotation time - re-analyze to repaint. */
  private static void rehighlightOpenProjects() {
    for (Project project : ProjectManager.getInstance().getOpenProjects()) {
      DaemonCodeAnalyzer.getInstance(project).restart("haxe: conditional compilation settings changed");
    }
  }

  @Override
  public void reset() {
    dimIntensity.setNumber(HaxeConditionalCompilationSettings.getInstance().getState().dimIntensityPercent);
  }
}
