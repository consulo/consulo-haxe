package com.intellij.plugins.haxe.ide.intention;

import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.editor.intention.IntentionContext;
import consulo.annotation.access.RequiredReadAction;
import org.jspecify.annotations.Nullable;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.language.editor.intention.IntentionExample;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalVarDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalVarDeclarationList;
import com.intellij.plugins.haxe.lang.psi.HaxePsiField;
import com.intellij.plugins.haxe.lang.psi.HaxeTypeTag;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeObjectLiteralClassModel;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluatorContext;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.model.type.SpecificHaxeClassReference;
import com.intellij.plugins.haxe.model.type.SpecificTypeReference;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.List;

import static com.intellij.plugins.haxe.util.HaxeElementGenerator.createTypeTag;
import consulo.localize.LocalizeValue;

public class AddTypeTagToFieldIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.AddTypeTagToFieldIntention";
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
    return HaxeLocalize.intentionAddTypeTagToFieldDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionAddTypeTagToFieldBefore(),
      HaxeLocalize.intentionAddTypeTagToFieldAfter()
    ));
  }

  public AddTypeTagToFieldIntention() {
  }


  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.add.type.tag");
  }

  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;



    HaxePsiField field = attemptToFindField(editor, file);;
    boolean isMissingTypeTag = field != null && field.getTypeTag() == null;
    if (isMissingTypeTag) {
      ResultHolder type = HaxeExpressionEvaluator.evaluate(field, new HaxeExpressionEvaluatorContext(field), null).result;
      return !(type == null || type.isUnknown()) ? getName() : null;
    }
    return null;
  }


  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();

    HaxePsiField field = attemptToFindField(editor, file);;
    boolean isMissingTypeTag = field != null && field.getTypeTag() == null;
    if (isMissingTypeTag) {
      ResultHolder type = HaxeExpressionEvaluator.evaluate(field, new HaxeExpressionEvaluatorContext(field), null).result;
      if (!(type == null || type.isUnknown())) {

        SpecificTypeReference typeReference = type.getType();
        String presentationString = typeReference.toPresentationString();

        // object literals needs to be handled in a different way as the Presentation string is usually shortened
        if (typeReference instanceof SpecificHaxeClassReference classReference) {
          HaxeClassModel haxeClassModel = classReference.getHaxeClassModel();
          if(haxeClassModel instanceof HaxeObjectLiteralClassModel objectLiteralModel) {
            presentationString =  objectLiteralModel.buildTypeString();
          }
        }

        HaxeTypeTag tag = createTypeTag(project, presentationString);
        field.addAfter(tag, field.getComponentName());
      }
    }

  }


  private HaxePsiField attemptToFindField(Editor editor, PsiFile file) {
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
    HaxeLocalVarDeclarationList varDeclarationList = PsiTreeUtil.getParentOfType(place, HaxeLocalVarDeclarationList.class);

    HaxePsiField field = null;
    if (varDeclarationList != null) {
      List<HaxeLocalVarDeclaration> list = varDeclarationList.getLocalVarDeclarationList();
      if (!list.isEmpty())field = list.get(list.size() - 1);
    } else if (place instanceof HaxePsiField psiField) {
      field = psiField;
    }else {
      field = PsiTreeUtil.getParentOfType(place, HaxePsiField.class);
    }
    return field;
  }


}