/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.spellchecker;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.lexer.HaxeDocTokenTypes;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.parser.HaxePsiDocCommentImpl;
import com.intellij.plugins.haxe.lang.psi.HaxeLongTemplateEntry;
import com.intellij.plugins.haxe.lang.psi.HaxeShortTemplateEntry;
import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeInactiveBody;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.spellcheker.text.TextContent;
import consulo.language.spellcheker.text.TextContent.Exclusion;
import consulo.language.spellcheker.text.TextContentBuilder;
import consulo.language.spellcheker.text.TextExtractor;
import consulo.language.spellcheker.text.util.EscapeUtils;
import consulo.language.spellcheker.text.util.PsiUtils;
import consulo.util.collection.ContainerUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static consulo.language.spellcheker.text.TextContent.TextDomain.COMMENTS;
import static consulo.language.spellcheker.text.TextContent.TextDomain.DOCUMENTATION;
import static consulo.language.spellcheker.text.TextContent.TextDomain.LITERALS;

/**
 * Extracts natural language text from Haxe comments, doc comments and string literals.
 */
@ExtensionImpl
public class HaxeTextExtractor extends TextExtractor {
    private static final TokenSet DOC_SERVICE_TOKENS =
        TokenSet.create(HaxeDocTokenTypes.DOC_START, HaxeDocTokenTypes.DOC_LEADING_ASTERISK, HaxeDocTokenTypes.DOC_END);

    private static final TokenSet STRING_QUOTES = TokenSet.create(HaxeTokenTypes.OPEN_QUOTE, HaxeTokenTypes.CLOSING_QUOTE);

    private static final Pattern DOC_TAG = Pattern.compile("(?m)^[ \\t]*(@[a-zA-Z]+)(?:[ \\t]+(\\S+))?");
    private static final Set<String> TAGS_WITH_NAME = Set.of("@param", "@throws", "@throw", "@exception", "@event");
    private static final String SEE_TAG = "@see";
    private static final Pattern FENCE_MARKER = Pattern.compile("[ \\t]*`{3,}([^`\\n]*)");
    private static final Pattern INLINE_CODE = Pattern.compile("`[^`\\n]+`");

    private static final TextContentBuilder MULTILINE_COMMENT_BUILDER =
        TextContentBuilder.FromPsi.removingIndents(" \t*").removingLineSuffixes(" \t*");

    private static final TextContentBuilder LINE_COMMENT_BUILDER =
        TextContentBuilder.FromPsi.removingIndents(" \t/").removingLineSuffixes(" \t");

    private static final TextContentBuilder DOC_BUILDER = TextContentBuilder.FromPsi
        .excluding(e -> DOC_SERVICE_TOKENS.contains(PsiUtilCore.getElementType(e)))
        .removingIndents(" \t")
        .removingLineSuffixes(" \t");

    private static final TextContentBuilder STRING_BUILDER = TextContentBuilder.FromPsi
        .excluding(e -> STRING_QUOTES.contains(PsiUtilCore.getElementType(e)))
        .withUnknown(e -> e instanceof HaxeShortTemplateEntry
            || e instanceof HaxeLongTemplateEntry
            || PsiUtilCore.getElementType(e) == HaxeTokenTypes.STRING_INVALID_ESCAPE);

    @Override
    @RequiredReadAction
    protected List<TextContent> buildTextContents(PsiElement element, Set<TextContent.TextDomain> allowedDomains) {
        boolean candidate = element instanceof PsiComment || element instanceof HaxeStringLiteralExpression;
        if (!candidate || PsiTreeUtil.getParentOfType(element, HaxeInactiveBody.class, false) != null) {
            return List.of();
        }

        if (element instanceof HaxePsiDocCommentImpl) {
            if (!allowedDomains.contains(DOCUMENTATION)) {
                return List.of();
            }
            return ContainerUtil.createMaybeSingletonList(buildDocContent(element));
        }

        if (element instanceof PsiComment) {
            if (!allowedDomains.contains(COMMENTS)) {
                return List.of();
            }
            IElementType type = PsiUtilCore.getElementType(element);
            if (type == HaxeTokenTypeSets.MML_COMMENT) {
                return ContainerUtil.createMaybeSingletonList(MULTILINE_COMMENT_BUILDER.build(element, COMMENTS));
            }
            if (type == HaxeTokenTypeSets.MSL_COMMENT) {
                List<PsiElement> roots = PsiUtils.getNotSoDistantSimilarSiblings(
                    element,
                    e -> PsiUtilCore.getElementType(e) == HaxeTokenTypeSets.MSL_COMMENT
                );
                List<TextContent> fragments = ContainerUtil.mapNotNull(roots, root -> LINE_COMMENT_BUILDER.build(root, COMMENTS));
                return ContainerUtil.createMaybeSingletonList(TextContent.joinWithWhitespace('\n', fragments));
            }
            return List.of();
        }

        if (!allowedDomains.contains(LITERALS)) {
            return List.of();
        }
        TextContent content = STRING_BUILDER.build(element, LITERALS);
        if (content == null) {
            return List.of();
        }
        return ContainerUtil.createMaybeSingletonList(EscapeUtils.replaceBackslashEscapes(content).trimWhitespace());
    }

    private static @Nullable TextContent buildDocContent(PsiElement element) {
        TextContent content = DOC_BUILDER.build(element, DOCUMENTATION);
        if (content == null) {
            return null;
        }

        List<Exclusion> exclusions = new ArrayList<>();
        List<TextRange> fences = findFences(content);
        for (TextRange fence : fences) {
            exclusions.add(Exclusion.markUnknown(fence));
        }

        Matcher tagMatcher = DOC_TAG.matcher(content);
        while (tagMatcher.find()) {
            String tagName = tagMatcher.group(1);
            int end = tagMatcher.end(1);
            if (SEE_TAG.equals(tagName)) {
                end = lineEnd(content, end);
            }
            else if (TAGS_WITH_NAME.contains(tagName) && tagMatcher.group(2) != null) {
                end = tagMatcher.end(2);
            }
            addIfFree(exclusions, Exclusion.exclude(new TextRange(tagMatcher.start(1), end)));
        }

        Matcher codeMatcher = INLINE_CODE.matcher(content);
        while (codeMatcher.find()) {
            addIfFree(exclusions, Exclusion.markUnknown(new TextRange(codeMatcher.start(), codeMatcher.end())));
        }

        exclusions.sort(Comparator.comparingInt(e -> e.start));
        return content.excludeRanges(exclusions).trimWhitespace();
    }

    private static void addIfFree(List<Exclusion> exclusions, Exclusion exclusion) {
        for (Exclusion existing : exclusions) {
            if (existing.start < exclusion.end && exclusion.start < existing.end) {
                return;
            }
        }
        exclusions.add(exclusion);
    }

    private static List<TextRange> findFences(CharSequence text) {
        List<TextRange> fences = new ArrayList<>();
        int fenceStart = -1;
        int lineStart = 0;
        while (lineStart <= text.length()) {
            int lineEnd = lineEnd(text, lineStart);
            Matcher marker = FENCE_MARKER.matcher(text.subSequence(lineStart, lineEnd));
            if (marker.matches()) {
                if (fenceStart < 0) {
                    fenceStart = lineStart;
                }
                else if (marker.group(1).isBlank()) {
                    fences.add(new TextRange(fenceStart, lineEnd));
                    fenceStart = -1;
                }
            }
            lineStart = lineEnd + 1;
        }
        if (fenceStart >= 0) {
            fences.add(new TextRange(fenceStart, text.length()));
        }
        return fences;
    }

    private static int lineEnd(CharSequence text, int from) {
        for (int i = from; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                return i;
            }
        }
        return text.length();
    }

    @Override
    public Language getLanguage() {
        return HaxeLanguage.INSTANCE;
    }
}
