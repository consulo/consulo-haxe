package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompletionMode;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;

import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.inImportOrUsing;
import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.isSimpleIdentifier;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Offers an arrow function and a function literal where the site expects a
 * function: a call or constructor argument, a type-tagged initializer, an
 * assignment or a return. The expected type comes from the static type
 * model here; in the compiler-only mode the compiler contributor adds the
 * same lookups from the server's expected type, so the suggestion appears
 * whatever the completion source.
 */
@ExtensionImpl
public class HaxeLambdaCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  public HaxeLambdaCompletionContributor() {
    CompletionProvider<CompletionParameters> provider = new CompletionProvider() {
      @Override
      public void addCompletions(CompletionParameters parameters,
                                    ProcessingContext context,
                                    CompletionResultSet result) {
        addLambdas(parameters, result);
      }
    };
    extend(CompletionType.BASIC, isSimpleIdentifier.andNot(inImportOrUsing), provider);
    extend(CompletionType.SMART, isSimpleIdentifier.andNot(inImportOrUsing), provider);
  }

  private static void addLambdas(CompletionParameters parameters, CompletionResultSet result) {
    PsiElement position = parameters.getPosition();
    if (HaxeCompilerSettings.getInstance(position.getProject()).getEffectiveCompletionMode() == HaxeCompletionMode.COMPILER_ONLY) return;
    HaxeReferenceExpression reference = PsiTreeUtil.getParentOfType(position, HaxeReferenceExpression.class);
    // in a chain the left side dictates the members; the expected type adds nothing
    if (reference == null || HaxeCompletionUtil.isInReferenceChain(position)) return;

    ResultHolder expected = HaxeExpectedEnumValueCompletionContributor.declaredExpectedType(reference);
    HaxeLambdaShape shape = HaxeLambdaShape.fromStatic(expected);
    if (shape != null) HaxeLambdaLookups.addTo(result, shape, parameters);
  }
}
