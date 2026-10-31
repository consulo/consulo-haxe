package com.intellij.plugins.haxe.ide.annotator.color;

import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.colorScheme.TextAttributesKey;
import consulo.application.dumb.DumbAware;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.hxml.psi.HXMLHxmlFile;
import com.intellij.plugins.haxe.hxml.psi.HXMLPath;
import com.intellij.plugins.haxe.hxml.psi.HXMLQualifiedName;
import com.intellij.plugins.haxe.hxml.psi.HXMLUnknownValue;
import com.intellij.plugins.haxe.ide.highlight.HXMLSyntaxHighlighter;
import com.intellij.plugins.haxe.ide.highlight.HaxeSyntaxHighlighterColors;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.util.UsefulPsiTreeUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiWhiteSpace;
import org.jspecify.annotations.NonNull;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.XML_SUB_TAG_START;


public class HaxeHxmlFastColorAnnotator implements Annotator, DumbAware {

    @Override
    public void annotate(PsiElement element, AnnotationHolder holder) {
        switch (element) {
            case HXMLQualifiedName psi -> {
                colorize(holder, psi, HXMLSyntaxHighlighter.CLASS_NAME);
            }
            case HXMLPath psi -> {
                colorize(holder, psi, HXMLSyntaxHighlighter.INCLUDE);
            }
            case HXMLHxmlFile psi -> {
                colorize(holder, psi, HXMLSyntaxHighlighter.INCLUDE);
            }
            case HXMLUnknownValue psi -> {
                holder.newAnnotation(HighlightSeverity.WEAK_WARNING, "Unknown HXML structure")
                        .range(element)
                        .create();
            }
            default -> {}
        }

    }


    private static void colorize(AnnotationHolder holder, PsiElement  element, TextAttributesKey attribute) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(element)
                .textAttributes(attribute).create();
    }
}
