package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.*;
import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.editor.intention.IntentionExample;
import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import org.jspecify.annotations.Nullable;

import java.util.List;


public class ConvertPropertyToVariableIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.ConvertPropertyToVariableIntention";
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue[] getGroupPath() {
    return new LocalizeValue[0];
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeLocalize.intentionConvertPropertyToVariableDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionConvertPropertyToVariableBefore(),
      HaxeLocalize.intentionConvertPropertyToVariableAfter()
    ));
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.property.to.var");
  }


  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;
    HaxeFieldDeclaration field = attemptToFindField(editor, file);

    if (field  == null) return null;
    if (field.getTypeTag() == null) return null;
    if (field.getPropertyDeclaration() == null) return null;

    return getName();
  }


  @Override
  protected void applyFix(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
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