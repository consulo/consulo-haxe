package com.intellij.plugins.haxe.ide.inspections.intentions;

import consulo.language.editor.intention.HighPriorityAction;
import com.intellij.codeInspection.util.IntentionName;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeBlockStatement;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;

import static com.intellij.plugins.haxe.ide.inspections.intentions.HaxeIntroduceUtil.findInsertBeforeElementForVariable;

public class HaxeIntroduceVariableIntention
  extends HaxeUnresolvedSymbolIntentionBase<HaxeReferenceExpression>
  implements HighPriorityAction {

  private final String expressionText;

  public HaxeIntroduceVariableIntention(HaxeReferenceExpression expression) {
    super(expression);
    PsiElement[] children = expression.getChildren();
    expressionText = children[children.length-1].getText();
  }


  @Override
  public @IntentionName String getText() {
    return HaxeBundle.message("haxe.intention.create.local.variable", expressionText);
  }


  @Override
  protected PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview) {
    HaxeBlockStatement block = PsiTreeUtil.getParentOfType(element, HaxeBlockStatement.class);
    if (block != null) {
      PsiElement insertBeforeElement = findInsertBeforeElementForVariable(element, block);
      PsiElement variableDeclaration = generateDeclaration(project).copy();
      block.addBefore(variableDeclaration, insertBeforeElement);
      block.addBefore(createNewLine(project), insertBeforeElement);
    }
    return element.getContainingFile();
  }


  private PsiElement generateDeclaration(Project project) {
    return HaxeElementGenerator.createStatementFromText(project, "var " + expressionText + ":" + guessElementTypeText() + ";");
  }




}
