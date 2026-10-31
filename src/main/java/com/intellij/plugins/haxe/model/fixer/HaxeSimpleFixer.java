package com.intellij.plugins.haxe.model.fixer;

import consulo.language.editor.intention.IntentionAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.language.psi.PsiFile;

abstract public class HaxeSimpleFixer implements IntentionAction {

  private final String text;

  public HaxeSimpleFixer(String text) {
    this.text = text;
  }

  @Override
  public String getText() {
    return this.text;
  }

  @Override
  public String getFamilyName() {
    return "semantic";
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    return true;
  }


  @Override
  public boolean startInWriteAction() {
    return true;
  }

}