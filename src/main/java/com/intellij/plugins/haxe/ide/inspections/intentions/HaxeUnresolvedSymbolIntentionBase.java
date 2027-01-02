package com.intellij.plugins.haxe.ide.inspections.intentions;

import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeReferenceImpl;
import com.intellij.plugins.haxe.model.HaxeBaseMemberModel;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeFieldModel;
import com.intellij.plugins.haxe.model.evaluator.HaxeCallExpressionEvaluatorCacheService;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluatorContext;
import com.intellij.plugins.haxe.model.evaluator.callexpression.HaxeCallExpressionEvaluation;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolver;
import com.intellij.plugins.haxe.model.type.HaxeTypeResolver;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.model.type.SpecificHaxeClassReference;
import com.intellij.plugins.haxe.util.HaxeNameKind;
import com.intellij.plugins.haxe.util.HaxeNameSuggesterUtil;
import consulo.codeEditor.Editor;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.inspection.EditorQuickFixOnPsiElement;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.intention.preview.IntentionPreviewInfo;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiParserFacade;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.intellij.plugins.haxe.util.HaxeResolveUtil.getLeftReference;

public abstract class HaxeUnresolvedSymbolIntentionBase<T extends PsiElement> extends EditorQuickFixOnPsiElement {

  protected final SmartPsiElementPointer<T> myPsiElementPointer;

  public HaxeUnresolvedSymbolIntentionBase(T element) {
    super(element);
    myPsiElementPointer = createPointer(element);
  }

   protected <T extends PsiElement> SmartPsiElementPointer<T> createPointer(T element) {
    return SmartPointerManager.getInstance(element.getProject()).createSmartPsiElementPointer(element);
  }




  public static @Nullable HaxeClass getTargetClass(HaxeReferenceExpression expression) {
    PsiElement[] children = expression.getChildren();

    if(children.length == 1) {
      return PsiTreeUtil.getStubOrPsiParentOfType(expression, HaxeClass.class);
    }else if (children[0] instanceof HaxeReference refChild) {
      HaxeExpressionEvaluatorContext evaluate = HaxeExpressionEvaluator.evaluate(refChild, null);
      ResultHolder result = evaluate.result;
      if(!result.isUnknown() && result.isClassType()) {
        if (result.getClassType() != null)return result.getClassType().getHaxeClass();
      }
    }
    return null;
  }

  @Override
  public IntentionPreviewInfo generatePreview(Project project, ProblemDescriptor previewDescriptor) {
    Editor editor = previewDescriptor.getEditor();
    PsiFile file = previewDescriptor.getFile();
    if (myPsiElementPointer.getElement() == null) return IntentionPreviewInfo.EMPTY;
    PsiElement target = getTargetPsi();
    PsiElement copy = target == null ? null : copyFileAndReturnClonedPsiElement(target);
    if (copy == null) return IntentionPreviewInfo.EMPTY;

    PsiFile changedFile = perform(project, copy, editor, true);
    // the target class may be in another file than the expression, so the text to compare with is taken from the changed file
    PsiFile originalFile = (PsiFile)changedFile.getOriginalFile().copy();
    // the whole files are compared to get the right line numbers, so both need identical formatting
    CodeStyleManager codeStyleManager = CodeStyleManager.getInstance(project);
    String originalText = codeStyleManager.reformat(originalFile, true).getText();
    String changedText = codeStyleManager.reformat(changedFile, true).getText();
    return new IntentionPreviewInfo.CustomDiff(HaxeFileType.INSTANCE, getPreviewName(), originalText, changedText, true);
  }




  protected PsiElement getTargetPsi() {
    return myPsiElementPointer.getElement();
  }

  protected String getPreviewName() {
    return null;
  }


  @Override
  public void invoke(Project project,
                     PsiFile file,
                     @Nullable Editor editor,
                     PsiElement startElement,
                     PsiElement endElement) {

    perform(project, myPsiElementPointer.getElement(), editor, false);
  }

  protected abstract PsiFile perform(Project project, PsiElement element, Editor editor, boolean preview);



  protected boolean needsToBeStatic() {
    if(hasClassReferenceCallie()) return true;
    if(hasFieldReferenceCallie()) return false;
    HaxeMethodDeclaration type = PsiTreeUtil.getParentOfType(myPsiElementPointer.getElement(), HaxeMethodDeclaration.class);
    if (type != null) {
      return type.getModel().isStatic();
    }

    HaxeFieldDeclaration field = PsiTreeUtil.getParentOfType(myPsiElementPointer.getElement(), HaxeFieldDeclaration.class);
    if (field != null) {
      return ((HaxeFieldModel)field.getModel()).isStatic();
    }
    return false;
  }

  private boolean hasFieldReferenceCallie() {
    HaxeExpression expression = null;
    if(myPsiElementPointer.getElement() instanceof  HaxeCallExpression callExpression) {
      expression = callExpression.getExpression();
    }else if(myPsiElementPointer.getElement() instanceof  HaxeReferenceExpression referenceExpression) {
      expression = referenceExpression;
    }
    HaxeReference leftReference = getLeftReference(expression);
    if(leftReference != null) {
      PsiElement resolve = leftReference.resolve();
      if(resolve instanceof HaxePsiField) {
        return true;
      }
    }
    return false;
  }

  protected  boolean needsToBePublic() {
    return hasClassReferenceCallie() || callieIsDifferentClass();
  }

  private boolean hasClassReferenceCallie() {
    HaxeExpression expression = null;
    if(myPsiElementPointer.getElement() instanceof  HaxeCallExpression callExpression) {
       expression = callExpression.getExpression();
    }else if(myPsiElementPointer.getElement() instanceof  HaxeReferenceExpression referenceExpression) {
      expression = referenceExpression;
    }
     if(expression != null)  {
       HaxeReference leftReference = getLeftReference(expression);
       if(leftReference instanceof HaxeReferenceImpl reference) {
       ResultHolder result = HaxeExpressionEvaluator.evaluate(leftReference).result;
         SpecificHaxeClassReference classType = result.getClassType();
         if(!result.isUnknown() && classType != null) {
           HaxeClass haxeClass = classType.getHaxeClass();
           if(haxeClass != null) {
             String name = haxeClass.getName();
             return  name != null && reference.textMatches(name);
           }
         }
         }
       }
    return false;
  }
  private boolean callieIsDifferentClass() {
    HaxeExpression expression = null;
    if(myPsiElementPointer.getElement() instanceof  HaxeCallExpression callExpression) {
      expression = callExpression.getExpression();
    }else if(myPsiElementPointer.getElement() instanceof  HaxeReferenceExpression referenceExpression) {
      expression = referenceExpression;
    }
     if(expression != null)  {
       HaxeReference leftReference = getLeftReference(expression);
       if(leftReference != null) {
       ResultHolder result = HaxeExpressionEvaluator.evaluate(leftReference).result;
         SpecificHaxeClassReference classType = result.getClassType();
         if(!result.isUnknown() && classType != null) {
           HaxeClass haxeClass = classType.getHaxeClass();
           if(haxeClass != null) {
             HaxeClass currentClass = PsiTreeUtil.getStubOrPsiParentOfType(expression, HaxeClass.class);
             return currentClass != haxeClass;
           }
         }
       }
     }
    return false;
  }

  protected <T extends PsiElement> T copyFileAndReturnClonedPsiElement(T psiElement) {
    return HaxeIntroduceUtil.copyFileAndReturnClonedPsiElement(psiElement);
  }

  /** The call's arguments; none for a call without an argument list. */
  protected static List<HaxeExpression> callArguments(HaxeCallExpression call) {
    HaxeCallExpressionList list = call.getExpressionList();
    return list == null ? List.of() : list.getExpressionList();
  }

  /** The arguments' evaluated types in order, for the import check of the generated declaration. */
  protected static List<ResultHolder> argumentTypes(List<HaxeExpression> arguments) {
    List<ResultHolder> types = new ArrayList<>();
    for (HaxeExpression expression : arguments) {
      types.add(HaxeExpressionEvaluator.evaluate(expression, null).result);
    }
    return types;
  }

  /**
   * The parameter list for the arguments ({@code name:Type,...}). An argument
   * of known type gets that type and a name the suggester derives from the
   * argument, unique among the earlier parameters and, for a declaration that
   * joins the call's scope (a local function), among the names visible at the
   * call. {@code pN} is the fallback name; an argument of unknown type gets it
   * without a type.
   */
  protected String parameterListFromArguments(List<HaxeExpression> arguments, boolean avoidNamesVisibleAtCall) {
    StringBuilder builder = new StringBuilder();
    Set<String> used = new HashSet<>();
    for (int i = 0; i < arguments.size(); i++) {
      HaxeExpression expression = arguments.get(i);
      ResultHolder type = HaxeExpressionEvaluator.evaluate(expression, null).result;
      String paramName = "p" + i;
      String typeTag = "";
      if (!type.isUnknown()) {
        HaxeExpression scope = avoidNamesVisibleAtCall ? expression : null;
        List<String> names = HaxeNameSuggesterUtil.suggest(expression, null, HaxeNameKind.VARIABLE, scope, used).names();
        if (!names.isEmpty()) {
          paramName = names.getFirst();
          used.add(paramName);
        }
        typeTag = ":" + getTypeName(type);
      }
      builder.append(paramName).append(typeTag);
      if (i + 1 != arguments.size()) {
        builder.append(",");
      }
    }
    return builder.toString();
  }

  /** The statement a generated body needs to compile for the return type: nothing for Void, a zero, false or null return otherwise. */
  protected static String defaultReturnStatement(String returnTypeText) {
    return switch (returnTypeText) {
      case SpecificHaxeClassReference.VOID -> "";
      case SpecificHaxeClassReference.INT -> " return 0;";
      case SpecificHaxeClassReference.FLOAT -> " return 0.0;";
      case SpecificHaxeClassReference.BOOL -> " return false;";
      default -> "return null;";
    };
  }

  /** Void for a call used as a statement, else the type the call's context asks for. */
  protected String callReturnTypeText(HaxeCallExpression call) {
    return call.getParent() instanceof HaxeBlockStatement ? SpecificHaxeClassReference.VOID : guessElementTypeText();
  }


  protected PsiElement createNewLine(Project project) {
    return PsiParserFacade.getInstance(project).createWhiteSpaceFromText("\n").copy();
  }

  private static ResultHolder findTypeFromAddExpression(HaxeBinaryExpression expression, PsiElement element) {
    HaxeExpression target = expression.getLeftExpression();
    if (target == element) {
      target = expression.getRightExpression();
    }

    if(target == null) return SpecificHaxeClassReference.getUnknown(expression).createHolder();
    ResultHolder result = HaxeExpressionEvaluator.evaluate(target, null).result;
    if (!result.isUnknown()) return result;
    return SpecificHaxeClassReference.getDynamic(target).createHolder();
  }

  protected String guessElementTypeText() {
    return getTypeName(guessElementType(myPsiElementPointer.getElement()));
  }
  public static ResultHolder guessElementType(PsiElement element) {
    PsiElement parent = element.getParent();
    if (parent instanceof HaxeCallExpressionList list) {
      return findTypeFromCallExpression(list, parent, element);
    }

    if (parent instanceof HaxeAssignExpression assign) {
      return findTypeFromAssignExpression(assign, element);
    }

    if (parent instanceof HaxeBinaryExpression expression) {
      return findTypeFromAddExpression(expression, element);
    }

    if (parent instanceof HaxeGuard) {
      return SpecificHaxeClassReference.getBool(parent).createHolder();
    }
    if(parent instanceof HaxeObjectLiteralElement objectLiteralElement) {
      ResultHolder resultType = guessObjectLiteralType(objectLiteralElement);
      if (resultType != null) return resultType;
    }

    if(parent instanceof HaxeExpressionList expressionList) {
      PsiElement parent1 = expressionList.getParent();
      if (parent1 instanceof  HaxeArrayLiteral arrayLiteral) {
        ResultHolder maybeArray = guessArrayLiteralType(expressionList, arrayLiteral);
        if (maybeArray != null) return maybeArray;
      }
    }

    if (parent instanceof HaxeVarInit init) {
      if(init.getParent() instanceof HaxePsiField declaration) {
        HaxeTypeTag tag = declaration.getTypeTag();
        if (tag != null) {
          ResultHolder tagType = HaxeTypeResolver.getTypeFromTypeTag(tag, declaration);
          if(!tagType.isUnknown()) {
            return tagType;
          }
        }
      }
    }
    return SpecificHaxeClassReference.getDynamic(parent).createHolder();
  }

  private static @Nullable ResultHolder guessArrayLiteralType(HaxeExpressionList expressionList, HaxeArrayLiteral arrayLiteral) {
    ResultHolder resultHolder = guessElementType(arrayLiteral);
    SpecificHaxeClassReference classType = resultHolder.getClassType();
    if(classType != null && !classType.isUnknown() && !classType.isDynamic()) {
      SpecificHaxeClassReference unknown = SpecificHaxeClassReference.getUnknown(expressionList);
      SpecificHaxeClassReference maybeArray = classType.tryCastTo(SpecificHaxeClassReference.createArray(unknown.createHolder(), expressionList));
      if(maybeArray != null && maybeArray.isArray()) {
        return maybeArray.getSpecifics()[0];
      }
    }
    return null;
  }

  private static @Nullable ResultHolder guessObjectLiteralType(HaxeObjectLiteralElement objectLiteralElement) {
    if (objectLiteralElement.getParent() instanceof  HaxeObjectLiteral objectLiteral) {
      ResultHolder resultHolder = guessElementType(objectLiteral);
      SpecificHaxeClassReference classType = resultHolder.getClassType();
      if(classType != null && resultHolder.isAnonymousType()) {
        HaxeClassModel haxeClassModel = classType.getHaxeClassModel();
        if(haxeClassModel != null) {
          HaxeGenericResolver genericResolver = classType.getGenericResolver();
          HaxeBaseMemberModel member = haxeClassModel.getMember(objectLiteralElement.getName(), genericResolver);
          if (member != null) {
            ResultHolder resultType = member.getResultType(genericResolver);
            if (resultType != null && !resultType.isUnknown()) {
              return resultType;
            }
          }
        }
      }
    }
    return null;
  }

  private static ResultHolder findTypeFromAssignExpression(HaxeAssignExpression assign, PsiElement element) {
    HaxeExpression expression = assign.getRightExpression();
    if (PsiTreeUtil.isAncestor(expression, element, false)) expression = assign.getLeftExpression();
    if(expression != null) {
      HaxeExpressionEvaluatorContext evaluated = HaxeExpressionEvaluator.evaluate(expression, null);
      ResultHolder result = evaluated.result;
      if (!result.isUnknown()) {
        return result;
      }
    }
    return SpecificHaxeClassReference.getUnknown(assign).createHolder();
  }

  private static ResultHolder findTypeFromCallExpression(HaxeCallExpressionList list, PsiElement parent, PsiElement element) {
    List<HaxeExpression> argList = list.getExpressionList();
    int index = argList.indexOf(element);

    if (index > -1) {
      if (parent.getParent() instanceof HaxeCallExpression callExpression) {
        if (callExpression.getExpression() instanceof HaxeReference reference) {
          PsiElement resolved = reference.resolve();
          if (resolved instanceof HaxeMethod method) {
            HaxeCallExpressionEvaluation validation = HaxeCallExpressionEvaluatorCacheService.cachedHaxeCallExpressionEvaluation(method, callExpression);
            if (validation != null) {
              Integer parameterIndex = validation.getArgumentToParameterMapping().get(index);
              if (parameterIndex != null) {
                ResultHolder paramType = validation.getParameterType(parameterIndex);
                if (paramType != null) return paramType;
              }
            }
          }
        }
      }
    }
    return SpecificHaxeClassReference.getDynamic(parent).createHolder();
  }

  protected String  getTypeName(ResultHolder holder) {
      if(holder.isClassType()) return holder.getClassType().toPresentationString();
      else if(holder.isFunctionType()) return holder.getFunctionType().toPresentationString();
      else if(holder.isEnumValueType()) return holder.getEnumValueType().getEnumClass().getClassName();
      else return SpecificHaxeClassReference.DYNAMIC;
  }
}
