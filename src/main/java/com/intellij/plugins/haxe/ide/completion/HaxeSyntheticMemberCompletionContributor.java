package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.project.Project;
import consulo.language.pattern.PsiElementPattern;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.fakes.HaxeSyntheticDeclarations;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.identifierInNewExpression;
import static com.intellij.plugins.haxe.ide.completion.HaxeCompletionUtil.isInReferenceChain;
import static com.intellij.plugins.haxe.ide.lookup.HaxeMemberLookupElement.createSynteticMember;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/** Completes the identifiers the compiler accepts without a declaration: {@code trace} and the untyped target-syntax calls. */
@ExtensionImpl
public class HaxeSyntheticMemberCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  private static final PsiElementPattern.Capture<PsiElement> ELEMENT_CAPTURE = psiElement()
    .inside(HaxeIdentifier.class)
    .andNot(psiElement().inside(HaxeType.class))
    // current = ID token
    // parent 1: HaxeIdentifier
    // parent 2: HaxeReference
    .and(psiElement().withSuperParent(2, HaxeReferenceExpression.class));

  public HaxeSyntheticMemberCompletionContributor() {
    extend(CompletionType.BASIC, ELEMENT_CAPTURE, new CompletionProvider() {
      @Override
      public void addCompletions(CompletionParameters parameters,
                                    ProcessingContext context,
                                    CompletionResultSet result) {
        boolean newExpression = identifierInNewExpression.accepts(parameters.getOriginalPosition());
        boolean inChain = isInReferenceChain(parameters.getPosition());
        if (!newExpression && !inChain) {
          addSyntheticMembers(result, parameters.getOriginalFile().getProject());
        }
      }
    });
  }

  private static void addSyntheticMembers(CompletionResultSet result, Project project) {
    result.addAllElements(createSynteticMember(HaxeSyntheticDeclarations.traceMethod(project).getComponentName()));
    for (HaxeMethod method : HaxeSyntheticDeclarations.targetSyntaxMethods(project)) {
      result.addAllElements(createSynteticMember(method.getComponentName()));
    }
  }
}
