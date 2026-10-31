package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.PrioritizedLookupElement;
import consulo.language.editor.completion.lookup.LookupElement;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyUtils;
import com.intellij.plugins.haxe.ide.lookup.HaxeMacroLookupElement;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.impl.ComponentNameScopeProcessor;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolver;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.resolve.ResolveState;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.intellij.plugins.haxe.ide.completion.HaxeCommonCompletionPattern.inReificationOrMacro;
import static com.intellij.plugins.haxe.ide.completion.HaxeMacroCompletionUtil.reificationLookupElement;
import static com.intellij.plugins.haxe.ide.completion.MacroCompletionData.reificationData;
import static com.intellij.plugins.haxe.ide.completion.MacroCompletionData.macroFunctionData;
import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.*;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeMacroCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  public static final Set<MacroCompletionData> REIFICATION_TYPES =
    Set.of(
      // reification expressions
      reificationData(MACRO_ARRAY_REIFICATION, "$a", "Array reification"),
      reificationData(MACRO_BLOCK_REIFICATION, "$b", "Block reification"),
      reificationData(MACRO_IDENTIFIER_REIFICATION, "$i", "Identifier reification"),
      reificationData(MACRO_FIELD_REIFICATION, "$p", "Field reification"),
      reificationData(MACRO_VALUE_REIFICATION, "$v", "Value / Enum Reification"),
      reificationData(MACRO_EXPRESSION_REIFICATION, "$e", "Expression reification"),
      reificationData(MACRO_EXPRESSION_REIFICATION, "$", "Expression reification"),
      // macro functions
      macroFunctionData(MACRO_IDENTIFIER, "$type", "Type tracing")
    );


  public HaxeMacroCompletionContributor() {
    extend(CompletionType.BASIC, inReificationOrMacro,
           new CompletionProvider() {
             @Override
             public void addCompletions(CompletionParameters parameters,
                                           ProcessingContext context,
                                           CompletionResultSet result) {
               reificationAndMacroIds(result, parameters.getOriginalPosition(), parameters.getOriginalFile());
             }
           });
  }

  @Override
  public void fillCompletionVariants(CompletionParameters parameters, CompletionResultSet result) {
    super.fillCompletionVariants(parameters, result);
  }


  private void reificationAndMacroIds(CompletionResultSet result, PsiElement position, PsiFile file) {
    addReificationsAndMacroFunctions(result);
    addMacroIdentifiers(result, position);
  }

  private static void addMacroIdentifiers(CompletionResultSet result, PsiElement position) {
    Set<HaxeComponentName> suggestedVariants = new HashSet<>();
    PsiTreeUtil.treeWalkUp(new ComponentNameScopeProcessor(suggestedVariants), position, null, new ResolveState());

    List<HaxeComponentName> members = HaxeHierarchyUtils.findMembersByWalkingTree(position);
    for (HaxeComponentName name : members) {
      // ignoring type definitions and method/function definitions
      HaxeModel model = HaxeBaseMemberModel.fromPsi(name);
      if ((model instanceof HaxeMethodModel) || (name.getParent() instanceof HaxeClass)) continue;
      result.addElement(HaxeMacroLookupElement.create(name, new HaxeGenericResolver()));

    }
  }

  private static void addReificationsAndMacroFunctions(CompletionResultSet result) {
    List<LookupElement> lookupElements = new ArrayList<>();
    addReificationSuggestions(lookupElements, REIFICATION_TYPES);
    result.addAllElements(lookupElements);
  }

  public static void addReificationSuggestions(List<LookupElement> result, Set<MacroCompletionData> macroCompletionData) {
    for (MacroCompletionData completionData : macroCompletionData) {
      LookupElement lookupElement = reificationLookupElement(completionData);
      LookupElement withPriorityZero = PrioritizedLookupElement.withPriority(lookupElement, 0);
      result.add(withPriorityZero);
    }
  }
}
