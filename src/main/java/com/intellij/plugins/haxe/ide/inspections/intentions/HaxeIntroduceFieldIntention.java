package com.intellij.plugins.haxe.ide.inspections.intentions;

import consulo.language.editor.CodeInsightUtilCore;
import com.intellij.codeInspection.util.IntentionName;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeTypeTag;
import com.intellij.plugins.haxe.model.type.HaxeTypeResolver;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.psi.PsiUtilCore;

import java.util.List;

/** Creates the field an unresolved reference names, after the last field declared before the use site. */
public class HaxeIntroduceFieldIntention extends HaxeIntroduceMemberIntentionBase {

  public HaxeIntroduceFieldIntention(HaxeReferenceExpression expression, HaxeClass targetClass) {
    super(expression, targetClass);
  }

  @Override
  public @IntentionName String getText() {
    return HaxeBundle.message("haxe.intention.create.field", expressionText, scopeName());
  }

  @Override
  protected PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview) {
    if (element instanceof HaxeReferenceExpression expression) {
      PsiFile containingFile = expression.getContainingFile();
      InsertInfo insertInfo = findInsertInfo(expression, preview);
      HaxeFieldDeclaration variableDeclaration = (HaxeFieldDeclaration)generateDeclaration(project).copy();
      PsiElement anchor = insertInfo.element();
      PsiUtilCore.ensureValid(anchor);
      if (insertInfo.isAfter()) {
        variableDeclaration = (HaxeFieldDeclaration)anchor.getParent().addAfter(variableDeclaration, anchor);
      }
      else {
        variableDeclaration = (HaxeFieldDeclaration)anchor.getParent().addBefore(variableDeclaration, anchor);
      }
      CodeInsightUtilCore.forcePsiPostprocessAndRestoreElement(containingFile);
      CodeStyleManager.getInstance(project)
        .reformatNewlyAddedElement(variableDeclaration.getParent().getNode(), variableDeclaration.getNode());
      if (!preview) {
        addImportsFor(variableDeclaration, anchor.getContainingFile());
      }
      return variableDeclaration.getContainingFile();
    }
    return element.getContainingFile();
  }

  /** Adds imports for the types in the guessed field type that the generated declaration cannot resolve. */
  private void addImportsFor(HaxeFieldDeclaration variableDeclaration, PsiFile containingFile) {
    HaxeTypeTag typeTag = variableDeclaration.getTypeTag();
    if (typeTag == null) return;
    ResultHolder guessedType = guessElementType(myPsiElementPointer.getElement());
    ResultHolder newElementType = HaxeTypeResolver.getTypeFromTypeTag(typeTag, containingFile);
    HaxeIntroduceUtil.findTypesRequiringImportsForFieldAndAddToFile(newElementType, guessedType, containingFile);
  }

  private HaxeFieldDeclaration generateDeclaration(Project project) {
    String privateKeyword = needsToBePublic() ? "public" : "private";
    String text = privateKeyword + (needsToBeStatic() ? " static" : "") + " var " + expressionText + ":" + guessElementTypeText() + ";";
    return HaxeElementGenerator.createVarDeclaration(project, text);
  }

  /** After the last member declared before the use site; before the first when none is. */
  @Override
  protected InsertInfo insertPointAmong(PsiElement expression, List<? extends PsiElement> members) {
    PsiElement element = members.getFirst();
    boolean isAfter = false;
    for (PsiElement next : members) {
      if (next.getTextRange().getEndOffset() < expression.getTextOffset()) {
        element = next;
        isAfter = true;
      }
      else {
        break;
      }
    }
    return new InsertInfo(element, isAfter);
  }
}
