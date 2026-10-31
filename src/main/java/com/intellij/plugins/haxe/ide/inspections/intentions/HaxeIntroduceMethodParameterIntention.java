package com.intellij.plugins.haxe.ide.inspections.intentions;

import com.intellij.codeInspection.util.IntentionName;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.psi.PsiUtilCore;

import java.util.List;

public class HaxeIntroduceMethodParameterIntention extends HaxeUnresolvedSymbolIntentionBase<HaxeReferenceExpression> {

  private final String myDeclarationName;
  private final String expressionText;


  public HaxeIntroduceMethodParameterIntention(HaxeReferenceExpression expression, HaxeMethodDeclaration declaration) {
    super(expression);
    PsiElement[] children = expression.getChildren();
    expressionText = children[children.length-1].getText();
    myDeclarationName = declaration.getName();
  }


  @Override
  public @IntentionName String getText() {
    return HaxeBundle.message("haxe.intention.create.parameter", expressionText, myDeclarationName);
  }



  @Override
  protected PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview) {
    HaxeMethodDeclaration methodDeclaration = PsiTreeUtil.getParentOfType(element, HaxeMethodDeclaration.class);

    if (methodDeclaration != null) {
      HaxeParameterList parameterList = methodDeclaration.getParameterList();
      HaxeParameter parameter = (HaxeParameter)generateParameter(project).copy();
      List<HaxeParameter> list = parameterList.getParameterList();
      if (list.isEmpty()) {
        parameterList.add(parameter);
      }else {
        PsiUtilCore.ensureValid(parameterList);
        PsiElement seperator = generateComma(project);
        parameterList.add(seperator);
        parameterList.add(parameter);

        CodeStyleManager.getInstance(project).reformat(parameterList);
      }
    }
    return element.getContainingFile();
  }


  private HaxeParameter generateParameter(Project project) {
    return HaxeElementGenerator.createParameter(project, expressionText + ":" + guessElementTypeText() );
  }
  private PsiElement generateComma(Project project) {
    return HaxeElementGenerator.createComma(project);
  }


}
