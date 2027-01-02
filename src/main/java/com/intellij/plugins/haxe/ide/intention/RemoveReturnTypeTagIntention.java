package com.intellij.plugins.haxe.ide.intention;

import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.editor.intention.IntentionContext;
import consulo.annotation.access.RequiredReadAction;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.language.editor.intention.IntentionExample;
import java.util.List;
import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeBlockStatement;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.HaxeMethodDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeTypeTag;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

import static com.intellij.plugins.haxe.util.UsefulPsiTreeUtil.findParentOfTypeButStopIfTypeIs;
import consulo.localize.LocalizeValue;

public class RemoveReturnTypeTagIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.RemoveReturnTypeTagIntention";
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
    return HaxeLocalize.intentionRemoveReturnTypeTagDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionRemoveReturnTypeTagBefore(),
      HaxeLocalize.intentionRemoveReturnTypeTagAfter()
    ));
  }

  public RemoveReturnTypeTagIntention() {
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.remove.return.type");
  }


  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;

    HaxeMethod myMethod =  attemptToFindMethod(editor, file);

    return myMethod instanceof HaxeMethodDeclaration declaration && declaration.getTypeTag() != null ? getName() : null;
  }


  @Override
  protected void applyFix(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeMethod myMethod =  attemptToFindMethod(editor, file);
    if (myMethod instanceof  HaxeMethodDeclaration declaration) {
      HaxeTypeTag tag = declaration.getTypeTag();
      if (tag != null) tag.delete();
    }
  }


  private @Nullable HaxeMethod attemptToFindMethod(Editor editor, PsiFile file) {
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
    if (place instanceof HaxeMethod method) {
      return method;
    }
    else if (place != null) {
      return findParentOfTypeButStopIfTypeIs(place, HaxeMethod.class, HaxeBlockStatement.class);
    }
    return null;
  }

}