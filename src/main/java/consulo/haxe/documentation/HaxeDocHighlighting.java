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
package consulo.haxe.documentation;

import consulo.colorScheme.EditorColorsManager;
import consulo.colorScheme.EditorColorsScheme;
import consulo.colorScheme.TextAttributes;
import consulo.colorScheme.TextAttributesKey;
import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.editor.highlight.SyntaxHighlighter;
import consulo.language.editor.highlight.SyntaxHighlighterFactory;
import consulo.language.lexer.Lexer;
import consulo.project.Project;
import consulo.ui.color.ColorValue;
import consulo.ui.color.RGBColor;
import org.jspecify.annotations.Nullable;
import consulo.util.lang.StringUtil;

/**
 * Consulo: stands in for IntelliJ's QuickDocHighlightingHelper / HtmlSyntaxInfoUtil - lexer-based syntax coloring of
 * a code snippet as HTML, using the global color scheme.
 */
public final class HaxeDocHighlighting {
    private HaxeDocHighlighting() {
    }

    public static String highlight(@Nullable Project project, Language language, String code, boolean block) {
        StringBuilder builder = new StringBuilder();
        if (block) {
            builder.append("<pre><code>");
        }
        SyntaxHighlighter highlighter = SyntaxHighlighterFactory.getSyntaxHighlighter(language, project, null);
        EditorColorsScheme scheme = EditorColorsManager.getInstance().getGlobalScheme();
        Lexer lexer = highlighter.getHighlightingLexer();
        lexer.start(code);
        IElementType type;
        while ((type = lexer.getTokenType()) != null) {
            String text = StringUtil.escapeXmlEntities(code.substring(lexer.getTokenStart(), lexer.getTokenEnd()));
            ColorValue color = foreground(scheme, highlighter.getTokenHighlights(type));
            if (color != null) {
                builder.append("<span style=\"color:").append(toHex(color)).append("\">").append(text).append("</span>");
            }
            else {
                builder.append(text);
            }
            lexer.advance();
        }
        if (block) {
            builder.append("</code></pre>");
        }
        return builder.toString();
    }

    private static @Nullable ColorValue foreground(EditorColorsScheme scheme, TextAttributesKey[] keys) {
        for (int i = keys.length - 1; i >= 0; i--) {
            TextAttributes attributes = scheme.getAttributes(keys[i]);
            if (attributes != null && attributes.getForegroundColor() != null) {
                return attributes.getForegroundColor();
            }
        }
        return null;
    }

    public static String toHex(ColorValue color) {
        RGBColor rgb = color.toRGB();
        return String.format("#%02x%02x%02x", rgb.getRed(), rgb.getGreen(), rgb.getBlue());
    }
}
