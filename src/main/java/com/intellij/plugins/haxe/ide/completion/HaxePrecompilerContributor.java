package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import com.intellij.plugins.haxe.lang.util.HaxeConditionalExpression;
import consulo.language.psi.PsiFile;
import consulo.language.util.ProcessingContext;

import java.util.Map;
import java.util.Set;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.PPEXPRESSION;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxePrecompilerContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  public HaxePrecompilerContributor() {
    extend(CompletionType.BASIC,
           psiElement().withElementType(PPEXPRESSION),
           new CompletionProvider() {
             @Override
             public void addCompletions(CompletionParameters parameters,
                                           ProcessingContext context,
                                           CompletionResultSet result) {
               addDefinitions(result, parameters.getOriginalFile());
             }
           });
  }

  private static void addDefinitions(CompletionResultSet resultSet, PsiFile targetFile) {
    Map<String, String> allDefinitions = HaxeConditionalExpression.definitionsFor(targetFile.getProject(), targetFile);
    Set<String> names = allDefinitions.keySet();
    for (String name : names) {
      if(!name.trim().isEmpty()) {
        String value = allDefinitions.get(name);
        if (value.trim().isEmpty()) {
          LookupElement lookupElement = LookupElementBuilder.create(name);
          resultSet.addElement(lookupElement);
        }else {
          LookupElement lookupElement = LookupElementBuilder.create(name).appendTailText(" (" + value + ")", true);
          resultSet.addElement(lookupElement);
        }
      }
    }
  }
}
