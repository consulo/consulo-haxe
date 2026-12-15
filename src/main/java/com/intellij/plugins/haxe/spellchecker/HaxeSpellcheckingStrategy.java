package com.intellij.plugins.haxe.spellchecker;

import consulo.application.dumb.DumbAware;
import consulo.application.util.registry.Registry;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.haxe.java.psi.PsiDocComment;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.spellcheker.SpellcheckingStrategy;
import consulo.language.spellcheker.tokenizer.Tokenizer;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.DOUBLE_QUOTE;
import consulo.haxe.java.psi.PsiMethod;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;


@ExtensionImpl
public class HaxeSpellcheckingStrategy extends SpellcheckingStrategy implements DumbAware {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

    // Consulo: no NamedElementTokenizer/DocCommentTokenizer; the platform's name-identifier and comment
    // tokenizers (myNameIdentifierOwnerTokenizer, myCommentTokenizer) cover the same elements
    private final HaxeStringLiteralTokenizer stringLiteralTokenizer = new HaxeStringLiteralTokenizer();

    @Override
    public Tokenizer getTokenizer(PsiElement element) {

        if (element instanceof PsiMethod psiMethod && psiMethod.isConstructor()) return EMPTY_TOKENIZER;

        if (element instanceof PsiDocComment) {
            return useTextLevelSpellchecking() ? EMPTY_TOKENIZER : myCommentTokenizer;
        }

        if (element instanceof HaxeStringLiteralExpression literalExpression) {
            return useTextLevelSpellchecking() ? EMPTY_TOKENIZER : stringLiteralTokenizer;
        }

        if (element instanceof PsiNameIdentifierOwner) {
            return myNameIdentifierOwnerTokenizer;
        }
        if (shouldIgnore(element)) {
            return EMPTY_TOKENIZER;
        }

        return super.getTokenizer(element);
    }

    private boolean shouldIgnore(PsiElement element) {
        // ignoring other types of comments if grazie spellchecking is enabled
        //  comments are handled by grazie through `HaxeGrazieTextExtractor`
        return element instanceof PsiComment comment && useTextLevelSpellchecking();
    }


    // Consulo: SpellcheckingStrategy has no useTextLevelSpellchecking() hook
    public boolean useTextLevelSpellchecking() {
        return Registry.is("spellchecker.grazie.enabled", false);
    }
}
