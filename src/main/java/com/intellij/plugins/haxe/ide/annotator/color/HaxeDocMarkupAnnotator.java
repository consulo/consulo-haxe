package com.intellij.plugins.haxe.ide.annotator.color;

import consulo.language.ast.ASTNode;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.colorScheme.TextAttributesKey;
import consulo.application.dumb.DumbAware;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import com.intellij.plugins.haxe.ide.documentation.settings.HaxeDocSettings;
import com.intellij.plugins.haxe.ide.highlight.HaxeSyntaxHighlighterColors;
import com.intellij.plugins.haxe.lang.lexer.HaxeDocTokenTypes;
import com.intellij.plugins.haxe.lang.parser.HaxeDocMarkdown;
import com.intellij.plugins.haxe.lang.parser.HaxePsiDocCommentImpl;
import consulo.language.psi.PsiElement;
import consulo.language.ast.TokenSet;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Doc comment markup coloring: haxedoc tags (@param, @see...) get the doc-tag
 * attribute, inline markdown code spans the doc-code attribute. Fenced code
 * blocks are handled by language injection instead (see HaxeDocFenceInjector),
 * so this only touches prose lines.
 */
public class HaxeDocMarkupAnnotator implements Annotator, DumbAware {

  // an inline code span on one line: `content` without inner backticks
  private static final Pattern INLINE_SPAN = Pattern.compile("`[^`\r\n]+`");

  private static final TokenSet DOC_TAG_TOKEN = TokenSet.create(HaxeDocTokenTypes.DOC_TAG_NAME);

  @Override
  public void annotate(PsiElement element, AnnotationHolder holder) {
    if (!(element instanceof HaxePsiDocCommentImpl docComment)) return;
    if (!HaxeDocSettings.getInstance().getState().highlightDocMarkup) return;
    // a doc comment in a dead branch keeps its uniform dimmed doc color
    // (HaxeInactiveCodeDimAnnotator) - markup accents would punch through it
    if (AnnotatorUtil.isInInactiveBranch(docComment)) return;

    for (ASTNode tag : docComment.getNode().getChildren(DOC_TAG_TOKEN)) {
      annotate(holder, tag.getTextRange(), HaxeSyntaxHighlighterColors.DOC_TAG);
    }
    for (HaxeDocMarkdown.DocLine line : HaxeDocMarkdown.scan(docComment).proseLines()) {
      Matcher matcher = INLINE_SPAN.matcher(line.text());
      while (matcher.find()) {
        TextRange range = TextRange.create(line.startOffset() + matcher.start(), line.startOffset() + matcher.end());
        annotate(holder, range, HaxeSyntaxHighlighterColors.DOC_CODE);
      }
    }
  }

  private static void annotate(AnnotationHolder holder, TextRange range, TextAttributesKey key) {
    holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
      .range(range)
      .textAttributes(key)
      .create();
  }
}
