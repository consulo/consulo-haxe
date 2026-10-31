package com.intellij.plugins.haxe.ide.inspections.intentions;

import consulo.language.editor.CodeInsightUtilCore;
import com.intellij.codeInspection.util.IntentionName;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeEnumValueDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.psi.PsiUtilCore;

import java.util.List;

/** Creates the enum value an unresolved reference names, after the enum's last value. */
public class HaxeIntroduceEnumValueIntention extends HaxeIntroduceMemberIntentionBase {

  public HaxeIntroduceEnumValueIntention(HaxeReferenceExpression expression, HaxeClass targetClass) {
    super(expression, targetClass);
  }

  @Override
  public @IntentionName String getText() {
    return HaxeBundle.message("haxe.intention.create.enum.value", expressionText, scopeName());
  }

  @Override
  protected PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview) {
    if (element instanceof HaxeReferenceExpression expression) {
      PsiFile containingFile = expression.getContainingFile();
      InsertInfo insertInfo = findInsertInfo(expression, preview);
      HaxeEnumValueDeclaration declaration = (HaxeEnumValueDeclaration)generateDeclaration(project).copy();
      PsiElement anchor = insertInfo.element();
      PsiUtilCore.ensureValid(anchor);
      if (insertInfo.isAfter()) {
        declaration = (HaxeEnumValueDeclaration)anchor.getParent().addAfter(declaration, anchor);
        anchor.getParent().addBefore(createNewLine(project), declaration);
      }
      else {
        declaration = (HaxeEnumValueDeclaration)anchor.getParent().addBefore(declaration, anchor);
        anchor.getParent().addAfter(createNewLine(project), declaration);
      }
      CodeInsightUtilCore.forcePsiPostprocessAndRestoreElement(containingFile);
      CodeStyleManager.getInstance(project)
        .reformatNewlyAddedElement(declaration.getParent().getNode(), declaration.getNode());
      return declaration.getContainingFile();
    }
    return element.getContainingFile();
  }

  private HaxeEnumValueDeclaration generateDeclaration(Project project) {
    return HaxeElementGenerator.createEnumValueDeclaration(project, expressionText);
  }

  /** After the last value, whatever the use site. */
  @Override
  protected InsertInfo insertPointAmong(PsiElement expression, List<? extends PsiElement> members) {
    return new InsertInfo(members.getLast(), true);
  }
}
