package com.intellij.plugins.haxe.model.fixer;

import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.localize.LocalizeValue;

abstract public class HaxeSimpleFixer implements LocalQuickFix {

  private final String text;

  public HaxeSimpleFixer(String text) {
    this.text = text;
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of(this.text);
  }


  public String getFamilyName() {
    return "semantic";
  }

  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    return true;
  }


  @Override
  public boolean startInWriteAction() {
    return true;
  }

}