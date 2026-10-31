package com.intellij.plugins.haxe.ide.intention;

import consulo.language.editor.intention.BaseIntentionAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;


public class ConvertPropertyToVariableIntention extends BaseIntentionAction {


  @Override
  public String getFamilyName() {
    return getText();
  }

  @Override
  public String getText() {
    return HaxeBundle.message("haxe.quickfix.property.to.var");
  }


  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return false;
    HaxeFieldDeclaration field = attemptToFindField(editor, file);

    if (field  == null) return false;
    if (field.getTypeTag() == null) return false;
    if (field.getPropertyDeclaration() == null) return false;

    return true;
  }


  @Override
  public void invoke(final Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    HaxeFieldDeclaration field = attemptToFindField(editor, file);
    if (field != null && field.getPropertyDeclaration() != null) {
      field.getPropertyDeclaration().delete();
    }
  }





  private HaxeFieldDeclaration attemptToFindField(Editor editor, PsiFile file) {
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
    if (place instanceof HaxeFieldDeclaration psiField) {
      return psiField;
    } else {
      return PsiTreeUtil.getParentOfType(place, HaxeFieldDeclaration.class);
    }
  }
}