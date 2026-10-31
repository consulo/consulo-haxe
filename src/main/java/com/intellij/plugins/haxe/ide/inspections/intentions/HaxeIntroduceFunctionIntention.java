package com.intellij.plugins.haxe.ide.inspections.intentions;

import com.intellij.codeInspection.util.IntentionName;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeBlockStatement;
import com.intellij.plugins.haxe.lang.psi.HaxeCallExpression;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.psi.util.PsiTreeUtil;

import static com.intellij.plugins.haxe.ide.inspections.intentions.HaxeIntroduceUtil.findInsertBeforeElementFunction;

/** Creates a local function for an unresolved call inside a block, its parameters derived from the call's arguments. */
public class HaxeIntroduceFunctionIntention extends HaxeUnresolvedSymbolIntentionBase<HaxeCallExpression> {

  private final String methodName;

  public HaxeIntroduceFunctionIntention(HaxeCallExpression callExpression) {
    super(callExpression);
    PsiElement[] children = callExpression.getExpression().getChildren();
    methodName = children[children.length - 1].getText();
  }

  @Override
  public @IntentionName String getText() {
    return HaxeBundle.message("haxe.intention.create.local.function", methodName);
  }

  @Override
  protected PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview) {
    HaxeBlockStatement block = PsiTreeUtil.getParentOfType(element, HaxeBlockStatement.class);
    if (block != null) {
      PsiElement anchor = findInsertBeforeElementFunction(element, block);
      PsiElement methodDeclaration = generateDeclaration(project).copy();
      anchor.getParent().addBefore(methodDeclaration, anchor);
      anchor.getParent().addBefore(createNewLine(project), anchor);
      CodeStyleManager.getInstance(project).reformat(methodDeclaration);
    }
    return element.getContainingFile();
  }

  private PsiElement generateDeclaration(Project project) {
    HaxeCallExpression call = myPsiElementPointer.getElement();
    String returnType = callReturnTypeText(call);
    String function = """
      function %s (%s):%s {
        %s
      }
      """
      .formatted(methodName, parameterListFromArguments(callArguments(call), true), returnType, defaultReturnStatement(returnType));
    return HaxeElementGenerator.createMethodDeclaration(project, function);
  }
}
