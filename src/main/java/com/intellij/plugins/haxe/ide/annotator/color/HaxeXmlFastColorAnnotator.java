package com.intellij.plugins.haxe.ide.annotator.color;

import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.colorScheme.TextAttributesKey;
import consulo.application.dumb.DumbAware;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.ide.highlight.HaxeSyntaxHighlighterColors;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.util.UsefulPsiTreeUtil;
import consulo.language.psi.PsiElement;
import org.jspecify.annotations.NonNull;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.XML_SUB_TAG_START;


public class HaxeXmlFastColorAnnotator implements Annotator, DumbAware {

    @Override
    public void annotate(PsiElement element, AnnotationHolder holder) {
        if (AnnotatorUtil.shouldSkipColorAnnotation(element)) return;

        if (isEndOfTag(element)) {
            colorize(holder, element, HaxeSyntaxHighlighterColors.INLINE_XML);
            return;
        }
        if (element instanceof HaxeXmlFragment fragment) {
            colorizeXmlFragment(fragment, holder);
            return;
        }
    }


    static boolean isEndOfTag(@NonNull PsiElement element) {
        if (element.getParent() instanceof HaxeXmlLiteralExpression xmlExpression) {
            if(element.textMatches(">")) {
                PsiElement next = UsefulPsiTreeUtil.getNextSiblingSkipWhiteSpacesAndComments(element);
                if (next instanceof HaxeXmlMarkupElement|| next.getNode().getElementType() == XML_SUB_TAG_START) {
                    return true;
                }
            }
        }
        if (element.getParent() instanceof HaxeXmlSubTagContainerStart tag) {
            boolean isLastChild = tag.getLastChild() == element;
            if (isLastChild && element.textMatches(">")) {
                return true;
            }
        }
        return false;
    }


    private static void colorizeXmlFragment(HaxeXmlFragment fragment, AnnotationHolder holder) {

        if (fragment instanceof HaxeMarkupAttributeValueString) {
            colorize(holder, fragment, HaxeSyntaxHighlighterColors.STRING);
        }

        if (fragment instanceof HaxeXmlMarkupAttributeName) {
            colorize(holder, fragment, HaxeSyntaxHighlighterColors.INLINE_XML_ATTRIBUTE_NAME);
        }


        if (fragment instanceof HaxeMarkupAttributeValueCurlyBlock block) {
            TextRange fullRange = fragment.getTextRange();
            int length = fullRange.getLength();

            TextRange start = fullRange.cutOut(TextRange.create(0, 1));
            TextRange end = fullRange.cutOut(TextRange.create(length - 1, length -1));

            colorize(holder, start, HaxeSyntaxHighlighterColors.INLINE_XML);
            colorize(holder, end, HaxeSyntaxHighlighterColors.INLINE_XML);

        }
    }


    private static void colorize(AnnotationHolder holder, PsiElement  element, TextAttributesKey attribute) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(element)
                .textAttributes(attribute).create();
    }
    private static void colorize(AnnotationHolder holder, TextRange range, TextAttributesKey attribute) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(range)
                .textAttributes(attribute).create();
    }
}
