package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.document.Document;
import consulo.application.dumb.DumbAware;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.ide.documentation.HaxeDocTags;
import com.intellij.plugins.haxe.ide.documentation.settings.HaxeDocSettings;
import com.intellij.plugins.haxe.lang.parser.HaxePsiDocCommentImpl;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Haxedoc tag completion: typing {@code @} at a doc comment line's content
 * start offers the known tags. Fences never reach this - completion inside
 * injected fragments is blocked, and their files carry no doc comment parent.
 */
@ExtensionImpl
public class HaxeDocTagCompletionContributor extends CompletionContributor implements DumbAware {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  // a tag position: line indentation, an optional leading asterisk, then the partial tag
  private static final Pattern TAG_POSITION = Pattern.compile("\\s*(\\*\\s*)?(@\\w*)");

  @Override
  public void fillCompletionVariants(CompletionParameters parameters, CompletionResultSet result) {
    if (!HaxeDocSettings.getInstance().getState().completeDocTags) return;
    if (PsiTreeUtil.getParentOfType(parameters.getPosition(), HaxePsiDocCommentImpl.class, false) == null) return;

    Document document = parameters.getEditor().getDocument();
    int offset = parameters.getOffset();
    int lineStart = document.getLineStartOffset(document.getLineNumber(offset));
    String linePrefix = document.getText(TextRange.create(lineStart, offset));
    Matcher tagPosition = TAG_POSITION.matcher(linePrefix);
    if (!tagPosition.matches()) return;

    CompletionResultSet tagResult = result.withPrefixMatcher(tagPosition.group(2));
    for (String tag : HaxeDocTags.ALL) {
      tagResult.addElement(LookupElementBuilder.create(tag).bold());
    }
    tagResult.stopHere();
  }
}
