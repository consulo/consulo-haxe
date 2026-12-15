/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.ide.inspections.resolve;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.scheme.InspectionManager;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.annotator.HaxeAnnotatingVisitor;
import com.intellij.plugins.haxe.ide.inspections.intentions.HaxeIntroduceFieldIntention;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataCompileTimeMeta;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.type.*;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import consulo.javascript.debugger.cdt.CDTProcessBase;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.intellij.plugins.haxe.ide.inspections.resolve.HaxeUnresolvedSymbolQuickFixes.*;
import static com.intellij.plugins.haxe.ide.inspections.intentions.HaxeUnresolvedSymbolIntentionBase.guessElementType;
import consulo.localize.LocalizeValue;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * Created by fedorkorotkov.
 */
@ExtensionImpl
public class HaxeUnresolvedSymbolInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeUnresolvedSymbol";
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.probable.bugs");
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }


  /** Doubles as the problem message on the descriptors below. */
  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspection.unresolved.symbol");
  }

  @Nullable
  @Override
  public ProblemDescriptor[] checkFile(PsiFile file, final InspectionManager manager, final boolean isOnTheFly) {
    if (!(file instanceof HaxeFile)) return null;
    // Debugger evaluate/watch fragments: when the running session's adapter
    // evaluates against the LIVE runtime (js-debug), the runtime legitimately
    // knows identifiers the PSI cannot — browser globals behind incomplete
    // externs, dynamically attached fields. "Unresolved" is not an error
    // there: the expression evaluates fine and the runtime provides the
    // completion, so the red markers would only cry wolf.
    if (file instanceof HaxeExpressionCodeFragment) {
      XDebugSession session = XDebuggerManager.getInstance(file.getProject()).getCurrentSession();
      // Consulo: upstream asks DapDebugProcess#evaluatesAgainstForeignRuntime (true for the node and browser
      // backends); here the JavaScript runtimes are debugged over consulo-javascript's Chrome DevTools processes
      // (HaxeNodeDebugProcess, the browser's BrowserCDTDebugProcess), while the DAP sessions (hashlink, hxcpp,
      // interp) run haxe native runtimes that match the PSI and keep the strict checks
      if (session != null
          && session.getDebugProcess() instanceof CDTProcessBase) {
        return null;
      }
    }
    final List<ProblemDescriptor> result = new ArrayList<>();
    new HaxeAnnotatingVisitor() {
      @Override
      protected void handleInncorrectModuleName(HaxeReferenceExpression reference) {
        String referenceName = reference.getReferenceName();
        result.add(manager.createProblemDescriptor(
                reference,
                reference.getRangeInElement(),
                HaxeBundle.message("haxe.semantic.module.must.start.upper.case"),
                ProblemHighlightType.GENERIC_ERROR,
                isOnTheFly
        ));
      }
      @Override
      protected void handleUnresolvedReference(HaxeReferenceExpression reference) {
        PsiElement nameIdentifier = reference.getReferenceNameElement();
        if (nameIdentifier == null) return;
        if (isPartOfImportStatement(reference)) {
          result.add(manager.createProblemDescriptor(
            nameIdentifier,
            TextRange.from(0, nameIdentifier.getTextLength()),
            getDisplayName().get(),
            ProblemHighlightType.ERROR,
            isOnTheFly
          ));
          return;
        }

        // ignore unnamed (avoid incorrect annotation for function bind etc.)
        if(reference.textMatches("_")&& !(reference.getParent() instanceof HaxeReference)) return;

        LocalQuickFix[] localQuickFixes = createQuickfixesIfAvailable(reference);

          if (reference.getParent() instanceof HaxeCallExpression callExpression) {
            HaxeExpression expression = callExpression.getExpression();

            if (expression == null) return;
            if(isOnTheFly) {
            // adding "hidden" problem descriptor to the rest of the callExpression for quickfix convenience
            // NOTE MLO: a normal annotation would be more preferable but i dont see any convenient way to add that
            // from this part of the code, and i dont want to duplicate this code to  a different inspection.

            // creating the range manually as no arg call expression wont have any Psi element that can be used as range for "();"
              TextRange expressionTextRange = callExpression.getTextRange();
              int identifierEnd = expression.getTextRange().getEndOffset();
              int startOffset = identifierEnd - expressionTextRange.getStartOffset();
              TextRange from = TextRange.from(startOffset, callExpression.getTextLength() - startOffset);
            result.add(manager.createProblemDescriptor(
                    callExpression,
                    from,
                    "",
                    ProblemHighlightType.INFORMATION,
                    isOnTheFly,
                    localQuickFixes
            ));
          }
        }
        if(isInsideMetadataToIgnore(nameIdentifier)) {
          return;
        }
        result.add(manager.createProblemDescriptor(
          nameIdentifier,
          nameIdentifier,
          getDisplayName().get(),
          ProblemHighlightType.LIKE_UNKNOWN_SYMBOL,
          isOnTheFly,
          localQuickFixes
        ));
      }
    }.visitFile(file);
    return ArrayUtil.toObjectArray(result, ProblemDescriptor.class);
  }

    private boolean isInsideMetadataToIgnore(PsiElement nameIdentifier) {
      HaxeMetadataCompileTimeMeta meta = PsiTreeUtil.getParentOfType(nameIdentifier, HaxeMetadataCompileTimeMeta.class);
      if(meta != null) {
        // TODO: other meta types whose parameter lists hold unresolvable values
        if(meta.isType(HaxeMetadataCompileTimeMeta.OP)) return true;
      }
      return false;
    }

  private LocalQuickFix[] createQuickfixesIfAvailable(HaxeReferenceExpression reference) {
    List<LocalQuickFix> list = new ArrayList<>();
    boolean isTypeReference = PsiTreeUtil.getParentOfType(reference, HaxeType.class) != null;
    HaxeClass targetClass = HaxeIntroduceFieldIntention.getTargetClass(reference);
    if (reference.getParent() instanceof HaxeCallExpression callExpression) {
      HaxeExpression expression = callExpression.getExpression();
      if (expression != null) {
        if (expression.getChildren().length == 1) {
          list.add(createFunctionQuickfix(callExpression));
        }
        if (targetClass instanceof HaxeClassDeclaration || targetClass instanceof HaxeExternClassDeclaration) {
          list.add(createMethodQuickfix(callExpression, targetClass));
        }
      }
    }else {
      PsiElement[] children = reference.getChildren();
        if (!isTypeReference) {
          if (children.length == 1) { // references is "local"
            list.add(createLocalVarQuickfix(reference));
            list.add(createMethodParameterQuickfix(reference));
          }
          if (targetClass instanceof HaxeClassDeclaration || targetClass instanceof HaxeExternClassDeclaration) {
            list.add(createFieldQuickfix(reference, targetClass));
          }
        } else {
          list.addAll(createTypeQuickFixes(reference));
        }

      checkIfExpectedTypeIsFunctionAndCreateQuickfixes(list, reference, targetClass);
    }
    return list.stream().filter(Objects::nonNull).toArray(LocalQuickFix[]::new);
  }

  private static void checkIfExpectedTypeIsFunctionAndCreateQuickfixes(List<LocalQuickFix> list, HaxeReferenceExpression reference, HaxeClass targetClass) {
    // methods should not be generated inside Object literal, find parent class;
    while (targetClass instanceof HaxeObjectLiteral) {
      targetClass = PsiTreeUtil.getStubOrPsiParentOfType(targetClass, HaxeClass.class);
    }
    if(targetClass == null) return;
    if(reference == null) return;

    if(targetClass.isEnum()) {
      list.add(createEnumValueQuickfix(reference, targetClass));
    }

    ResultHolder resultHolder = guessElementType(reference);
    if(resultHolder.isFunctionType()) {
      SpecificFunctionReference functionReference = resultHolder.getFunctionType();
      list.add(createMethodQuickfix(functionReference, reference, targetClass));
    }
    if(resultHolder.isTypeDef() || resultHolder.isNullWrappedType()) {
      SpecificTypeReference specificTypeReference = resultHolder.getClassType().fullyResolveTypeDefAndUnwrapNullTypeReference();
      if(specificTypeReference instanceof SpecificFunctionReference functionReference) {
        list.add(createMethodQuickfix(functionReference, reference, targetClass));
      }
      if(specificTypeReference instanceof SpecificHaxeClassReference classReference
         && classReference.getHaxeClassModel() != null
         && classReference.getHaxeClassModel().isCallable()) {
        list.addAll(createMethodQuickfixesForCallable(reference, classReference.getHaxeClassModel(), targetClass));
      }
    }else if (resultHolder.getClassType() != null) {
      HaxeClassModel haxeClassModel = resultHolder.getClassType().getHaxeClassModel();
      if(haxeClassModel != null && haxeClassModel.isCallable()) {
        list.addAll(createMethodQuickfixesForCallable(reference, haxeClassModel, targetClass));
      }
    }
  }




  private boolean isPartOfImportStatement(HaxeReferenceExpression reference) {
    PsiElement parent = reference.getParent();
    while (parent instanceof HaxeReferenceExpression) {
      parent = parent.getParent();
    }
    return parent instanceof HaxeImportStatement;
  }
}
