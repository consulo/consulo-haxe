package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.impl.internal.completion.CompletionUtil;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.pattern.StandardPatterns;
import com.intellij.plugins.haxe.lang.psi.*;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import org.jspecify.annotations.NonNull;

import java.util.*;

import static consulo.language.editor.impl.internal.completion.CompletionUtil.DUMMY_IDENTIFIER_TRIMMED;
import static consulo.language.pattern.PlatformPatterns.psiElement;
import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.*;
import static com.intellij.plugins.haxe.ide.completion.HaxeCompletionUtil.isPreviousTextHash;
import static com.intellij.plugins.haxe.ide.completion.HaxeKeywordCompletionUtil.*;
import consulo.language.editor.completion.CompletionProvider;


public class HaxePPKeywordCompletionContributor extends CompletionContributor {

  public HaxePPKeywordCompletionContributor() {
    extend(CompletionType.BASIC,
           psiElement().inFile(StandardPatterns.instanceOf(HaxeFile.class))
             .andNot(idInExpression.and(inComplexExpression)),
           new CompletionProvider<>() {
             @Override
             protected void addCompletions(CompletionParameters parameters,
                                           ProcessingContext context,
                                           CompletionResultSet result) {
               suggestKeywords(parameters.getPosition(), result, context);
             }
           });
  }


  private static void suggestKeywords(PsiElement position, CompletionResultSet result, ProcessingContext context) {

    List<LookupElement> lookupElements = new ArrayList<>();


    if (isPreviousTextHash(position)) {
      addKeywords(lookupElements, PP_KEYWORDS, 2.0f);
      String prefix = createLookupString(position);
      CompletionResultSet set = result.withPrefixMatcher(prefix);
      set.addAllElements(lookupElements);
    }else {
      addKeywords(lookupElements, PP_KEYWORDS, -0.2f);
      result.addAllElements(lookupElements);
    }
  }

  private static @NonNull String createLookupString(PsiElement position) {
    return "#" + position.getText().replace(DUMMY_IDENTIFIER_TRIMMED, "");
  }


}
