package com.intellij.plugins.haxe.ide.documentation.settings;

import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.application.ApplicationManager;
import consulo.configurable.Configurable;
import consulo.project.Project;
import consulo.project.ProjectManager;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.language.psi.PsiManager;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.ui.ex.awt.FormBuilder;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

/**
 * Settings | Languages & Frameworks | Haxe | Documentation: the doc comment
 * editor behaviors, each an independent opt-out.
 */
@ExtensionImpl
public class HaxeDocSettingsConfigurable implements Configurable {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public String getId() {
    return "settings.haxe.docs";
  }

  @Override
  public String getParentId() {
    return "settings.haxe";
  }


  private final JBCheckBox injectCodeFences =
    new JBCheckBox(HaxeBundle.message("haxe.settings.docs.inject.code.fences"));
  private final JBCheckBox highlightDocMarkup =
    new JBCheckBox(HaxeBundle.message("haxe.settings.docs.highlight.markup"));
  private final JBCheckBox completeDocTags =
    new JBCheckBox(HaxeBundle.message("haxe.settings.docs.complete.tags"));
  private final JBCheckBox enterKeepsIndentation =
    new JBCheckBox(HaxeBundle.message("haxe.settings.docs.enter.keeps.indentation"));

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.settings.docs.name");
  }

  @Override
  public @Nullable JComponent createComponent() {
    return FormBuilder.createFormBuilder()
      .addComponent(injectCodeFences)
      .addComponent(highlightDocMarkup)
      .addComponent(completeDocTags)
      .addComponent(enterKeepsIndentation)
      .addComponentFillVertically(new JPanel(), 0)
      .getPanel();
  }

  @Override
  public boolean isModified() {
    HaxeDocSettings.State state = HaxeDocSettings.getInstance().getState();
    return state.injectCodeFences != injectCodeFences.isSelected()
           || state.highlightDocMarkup != highlightDocMarkup.isSelected()
           || state.completeDocTags != completeDocTags.isSelected()
           || state.enterKeepsIndentation != enterKeepsIndentation.isSelected();
  }

  @Override
  public void apply() {
    HaxeDocSettings.State state = HaxeDocSettings.getInstance().getState();
    boolean visualsChanged = state.injectCodeFences != injectCodeFences.isSelected()
                             || state.highlightDocMarkup != highlightDocMarkup.isSelected();
    state.injectCodeFences = injectCodeFences.isSelected();
    state.highlightDocMarkup = highlightDocMarkup.isSelected();
    state.completeDocTags = completeDocTags.isSelected();
    state.enterKeepsIndentation = enterKeepsIndentation.isSelected();
    if (visualsChanged) {
      rehighlightOpenProjects();
    }
  }

  /** Cached injections and highlighting survive a settings change - drop and re-analyze. */
  private static void rehighlightOpenProjects() {
    for (Project project : ProjectManager.getInstance().getOpenProjects()) {
      ApplicationManager.getApplication().runWriteAction(() -> PsiManager.getInstance(project).dropPsiCaches());
      DaemonCodeAnalyzer.getInstance(project).restart("haxe: doc settings changed");
    }
  }

  @Override
  public void reset() {
    HaxeDocSettings.State state = HaxeDocSettings.getInstance().getState();
    injectCodeFences.setSelected(state.injectCodeFences);
    highlightDocMarkup.setSelected(state.highlightDocMarkup);
    completeDocTags.setSelected(state.completeDocTags);
    enterKeepsIndentation.setSelected(state.enterKeepsIndentation);
  }
}
