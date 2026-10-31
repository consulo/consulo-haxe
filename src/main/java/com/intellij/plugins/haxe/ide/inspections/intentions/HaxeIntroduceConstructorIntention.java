package com.intellij.plugins.haxe.ide.inspections.intentions;

import consulo.language.editor.intention.HighPriorityAction;
import com.intellij.codeInspection.util.IntentionName;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeConstructorDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeNewExpression;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.model.HaxeParameterModel;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.codeStyle.CodeStyleManager;

import java.util.List;

import static com.intellij.plugins.haxe.ide.inspections.intentions.HaxeIntroduceUtil.findInsertAfterElementForMethod;
import static com.intellij.plugins.haxe.ide.inspections.intentions.HaxeIntroduceUtil.findTypesRequiringImportsForMethodAndAddToFile;

/** Creates the constructor an unresolved {@code new} names, its parameters derived from the call's arguments. */
public class HaxeIntroduceConstructorIntention
        extends HaxeUnresolvedSymbolIntentionBase<HaxeNewExpression>
        implements HighPriorityAction {

    protected final SmartPsiElementPointer<HaxeClass> myPsiTargetPointer;
    private final String typeName;

    public HaxeIntroduceConstructorIntention(HaxeNewExpression newExpression, HaxeClass targetClass) {
        super(newExpression);
        typeName = newExpression.getType().getReferenceExpression().getText();
        myPsiTargetPointer = createPointer(targetClass);
    }

    @Override
    public @IntentionName String getText() {
        return HaxeBundle.message("haxe.intention.create.constructor", typeName);
    }

    @Override
    protected String getPreviewName() {
        HaxeClass aClass = myPsiTargetPointer.getElement();
        return aClass == null ? null : aClass.getQualifiedName();
    }

    @Override
    protected PsiElement getTargetPsi() {
        return findInsertAfterElementForMethod(myPsiElementPointer.getElement(), myPsiTargetPointer.getElement(), false);
    }

    @Override
    protected PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview) {
        PsiElement anchor = findInsertAfterElementForMethod(element, myPsiTargetPointer.getElement(), preview);

        PsiElement constructorDeclaration = generateConstructorDeclaration(project).copy();
        constructorDeclaration = anchor.getParent().addAfter(constructorDeclaration, anchor);
        anchor.getParent().addBefore(createNewLine(project), constructorDeclaration);
        constructorDeclaration = CodeStyleManager.getInstance(project).reformat(constructorDeclaration);

        if (!preview && constructorDeclaration instanceof HaxeConstructorDeclaration declaration) {
            HaxeMethodModel newModel = declaration.getModel();
            List<HaxeParameterModel> parameters = newModel.getParameters();
            ResultHolder returnType = newModel.getReturnType(null);
            ResultHolder knownReturnType = guessElementType(myPsiElementPointer.getElement());
            if (knownReturnType.isDynamic() || knownReturnType.isUnknown()) knownReturnType = null;
            findTypesRequiringImportsForMethodAndAddToFile(parameters, argumentTypes(arguments()), returnType, knownReturnType, anchor.getContainingFile());
        }
        return anchor.getContainingFile();
    }

    private PsiElement generateConstructorDeclaration(Project project) {
        String function = """
                public function new (%s) {

                }
                """
                .formatted(parameterListFromArguments(arguments(), false));
        return HaxeElementGenerator.createConstructorDeclaration(project, function);
    }

    private List<HaxeExpression> arguments() {
        HaxeNewExpression element = myPsiElementPointer.getElement();
        return element == null ? List.of() : element.getExpressionList();
    }
}
