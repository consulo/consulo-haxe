package com.intellij.plugins.haxe.ide.intention;

import consulo.language.editor.intention.BaseIntentionAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.HaxeFieldModel;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;

import java.util.List;

public abstract class ConvertVariableToPropertyIntentionBase extends BaseIntentionAction {

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return false;
    HaxePsiField field = attemptToFindFieldDeclaration(editor, file);

    if (field  == null) return false;

    if (field.getTypeTag() == null) return false;
    if (field.getVarInit() != null) return false;
    if (field.getModel() instanceof HaxeFieldModel model) {
      if (model.hasModifier(HaxePsiModifier.INLINE)) return false;
      if (model.isProperty()) return false;
    }else {
      return false;
    }

    return true;
  }


  @Override
  public void invoke(final Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    HaxePsiField field = attemptToFindFieldDeclaration(editor, file);
    if (field!= null) {
      HaxePsiField element = getTempProperty(project, field);
      PsiElement copy = HaxeElementGenerator.createVarDeclaration(project, element.getText()).copy();
      field.replace(copy);
    }

  }

  private HaxePsiField getTempProperty(Project project,  HaxePsiField field) {
    HaxePsiField element = (HaxePsiField)field.copy();
    HaxePropertyDeclaration declaration = generateTmpDeclaration(project);
    HaxeComponentName name = element.getComponentName();
    HaxeIdentifier identifier = name.getIdentifier();

    name.addAfter(declaration, identifier);
    return element;
  }

  private HaxePropertyDeclaration generateTmpDeclaration(Project project) {
    return (HaxePropertyDeclaration)HaxeElementGenerator.createVarDeclaration(project, getPropertyElementString())
      .getPropertyDeclaration().copy();
  }

  protected abstract String getPropertyElementString();


  private HaxeFieldDeclaration attemptToFindFieldDeclaration(Editor editor, PsiFile file) {
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeLocalVarDeclarationList varDeclarationList = PsiTreeUtil.getParentOfType(place, HaxeLocalVarDeclarationList.class);

    HaxeFieldDeclaration declaration = null;
    if (varDeclarationList != null) {
      List<HaxeLocalVarDeclaration> list = varDeclarationList.getLocalVarDeclarationList();
      if (!list.isEmpty()){
        if(list.get(list.size() - 1) instanceof HaxeFieldDeclaration fieldDeclaration){
          declaration = fieldDeclaration;
        }
      }
    }
    else if (place instanceof HaxeFieldDeclaration fieldDeclaration) {
      declaration = fieldDeclaration;
    }
    else {
      declaration = PsiTreeUtil.getParentOfType(place, HaxeFieldDeclaration.class);
    }
    return declaration;
  }
}