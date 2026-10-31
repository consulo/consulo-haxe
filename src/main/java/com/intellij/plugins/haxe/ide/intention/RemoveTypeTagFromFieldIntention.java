package com.intellij.plugins.haxe.ide.intention;

import consulo.language.editor.intention.BaseIntentionAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalVarDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalVarDeclarationList;
import com.intellij.plugins.haxe.lang.psi.HaxePsiField;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;

import java.util.List;

public class RemoveTypeTagFromFieldIntention extends BaseIntentionAction {


  @Override
  public String getFamilyName() {
    return getText();
  }
  @Override
  public String getText() {
    return HaxeBundle.message("haxe.quickfix.remove.type.tag");
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return false;
    HaxePsiField myField = attemptToFindField(editor, file);
    return  myField != null && myField.getTypeTag() != null;
  }


  @Override
  public void invoke(final Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    HaxePsiField myField = attemptToFindField(editor, file);
    if (myField != null && myField.getTypeTag() != null) {
      myField.getTypeTag().delete();
    }
  }


  private HaxePsiField attemptToFindField(Editor editor, PsiFile file) {
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeLocalVarDeclarationList varDeclarationList = PsiTreeUtil.getParentOfType(place, HaxeLocalVarDeclarationList.class);
    HaxePsiField myField = null;
    if (varDeclarationList != null) {
      List<HaxeLocalVarDeclaration> list = varDeclarationList.getLocalVarDeclarationList();
      if (!list.isEmpty())myField = list.get(list.size() - 1);
    } else if (place instanceof HaxePsiField psiField) {
      myField = psiField;
    }else {
      myField = PsiTreeUtil.getParentOfType(place, HaxePsiField.class);
    }
    return myField;
  }


}