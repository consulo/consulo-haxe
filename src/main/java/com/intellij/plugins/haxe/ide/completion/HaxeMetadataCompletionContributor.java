package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.pattern.PsiElementPattern;
import com.intellij.plugins.haxe.ide.lookup.HaxeLookupElement;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataCompileTimeMeta;
import com.intellij.plugins.haxe.metadata.util.HaxeMetadataArguments;
import com.intellij.plugins.haxe.util.HaxeAbstractForwardUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;

import java.util.ArrayList;
import java.util.List;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import static com.intellij.plugins.haxe.ide.completion.HaxeCompletionUtil.isInMetadataOfType;
import static com.intellij.plugins.haxe.ide.completion.HaxeCompletionUtil.isInReferenceChain;
import static com.intellij.plugins.haxe.lang.psi.impl.HaxeReferenceSuggestionUtil.addAbstractUnderlyingClassSuggestions;
import static com.intellij.plugins.haxe.metadata.psi.HaxeMeta.*;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeMetadataCompletionContributor extends CompletionContributor {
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


    public HaxeMetadataCompletionContributor() {
    extend(CompletionType.BASIC, ELEMENT_CAPTURE,
           new CompletionProvider() {
             @Override
             public void addCompletions(CompletionParameters parameters,
                                           ProcessingContext context,
                                           CompletionResultSet result) {
                 PsiElement position = parameters.getPosition();
                 if (!isInReferenceChain(position)) {
                     HaxeMetadataCompileTimeMeta meta = PsiTreeUtil.getParentOfType(position, HaxeMetadataCompileTimeMeta.class);
                     if (meta != null) {
                         addArgumentCandidates(result, meta, position);
                     }
                     if (isInMetadataOfType(position, FORWARD)) {
                         addForwardMemberCompletion(result, parameters);
                     }
                 }
             }
           });
  }

    /** The metadata's argument values ({@link HaxeMetadataArguments}); analyzer options show bare, they carry no type. */
    private static void addArgumentCandidates(CompletionResultSet resultSet, HaxeMetadataCompileTimeMeta meta, PsiElement position) {
        List<HaxeNamedComponent> candidates = HaxeMetadataArguments.candidates(meta, position);
        if (candidates.isEmpty()) return;
        boolean bare = meta.isType(ANALYZER);
        for (HaxeNamedComponent candidate : candidates) {
            LookupElementBuilder lookup = HaxeLookupElementFactory.create(candidate, null);
            resultSet.addElement(bare ? lookup.withTailText(null).withTypeText(null) : lookup);
        }
        resultSet.stopHere();
    }

    private static void addForwardMemberCompletion(final CompletionResultSet resultSet,
                                                   CompletionParameters parameters) {

        PsiElement position = parameters.getPosition();
        if (HaxeAbstractForwardUtil.isElementInForwardMeta(position)) {
            HaxeReference haxeReference = PsiTreeUtil.getParentOfType(position, HaxeReference.class);
            if(haxeReference != null) {
                List<HaxeLookupElement> members = new ArrayList<>();
                addAbstractUnderlyingClassSuggestions(members, haxeReference);
                List<LookupElement> lookupElements = members.stream().map(LookupElement.class::cast).toList();
                resultSet.addAllElements(lookupElements);
                resultSet.stopHere();
            }
        }
    }
}
