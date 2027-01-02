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
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolver;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.model.type.SpecificTypeReference;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.haxe.java.psi.PsiParameterList;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

import static com.intellij.plugins.haxe.util.HaxeElementGenerator.createTypeTag;
import static com.intellij.plugins.haxe.util.UsefulPsiTreeUtil.findParentOfTypeButStopIfTypeIs;
import consulo.localize.LocalizeValue;

public class AddReturnTypeTagIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.AddReturnTypeTagIntention";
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
    return HaxeLocalize.intentionAddReturnTypeTagDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionAddReturnTypeTagBefore(),
      HaxeLocalize.intentionAddReturnTypeTagAfter()
    ));
  }

  public AddReturnTypeTagIntention() {
  }


  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.add.return.type");
  }

  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;

    HaxeMethod method = attemptToFindMethod(editor, file);

    boolean isMissingTypeTag = method != null
                               && method.getModel() != null
                               && !method.isConstructor()
                               && method instanceof HaxeMethodDeclaration declaration
                               && declaration.getTypeTag() == null;
    if (isMissingTypeTag) {
      return !( getReturnType(method) == null) ? getName() : null;
    }
    return null;
  }


  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeMethod method = attemptToFindMethod(editor, file);
    if (method != null) {
      ResultHolder returnType = getReturnType(method);

      String typeText = returnType.isUnknown() ? SpecificTypeReference.VOID : returnType.getType().toPresentationString();
      HaxeTypeTag tag = createTypeTag(project, typeText);
      PsiParameterList list = method.getParameterList();
      PsiElement element = PsiTreeUtil.nextVisibleLeaf(list);
      method.addAfter(tag, element);
    }
  }

  private static ResultHolder getReturnType(HaxeMethod method) {
    HaxeMethodModel model = method.getModel();
    HaxeGenericResolver resolver = model.getGenericResolver(null);
    resolver = resolver.withTypeParametersAsType(model.getGenericParams());
    return model.getReturnType(resolver);
  }


  private @Nullable HaxeMethod attemptToFindMethod(Editor editor, PsiFile file) {
    PsiElement place = file.findElementAt(editor.getCaretModel().getOffset());
   if (place instanceof HaxeMethod method) {
     return method;
    }else if (place != null){
     return findParentOfTypeButStopIfTypeIs(place, HaxeMethod.class, HaxeBlockStatement.class);
    }
    return null;
  }



}