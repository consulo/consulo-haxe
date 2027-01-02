package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalVarDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalVarDeclarationList;
import com.intellij.plugins.haxe.lang.psi.HaxePsiField;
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

public class RemoveTypeTagFromFieldIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.RemoveTypeTagFromFieldIntention";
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
    return HaxeLocalize.intentionRemoveTypeTagFromFieldDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionRemoveTypeTagFromFieldBefore(),
      HaxeLocalize.intentionRemoveTypeTagFromFieldAfter()
    ));
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.remove.type.tag");
  }

  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;
    HaxePsiField myField = attemptToFindField(editor, file);
    return myField != null && myField.getTypeTag() != null ? getName() : null;
  }


  @Override
  protected void applyFix(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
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