package com.intellij.plugins.haxe.ide.formatter;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyle;
import consulo.language.codeStyle.property.CodeStyleValues;

import java.util.ArrayList;
import java.util.List;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets.MSL_COMMENT;
import consulo.annotation.component.ExtensionImpl;

/**
 * Puts a space after the "//" of a line comment, as haxe-formatter's
 * printCommentLine does: "//text" becomes "// text". Content that starts
 * with '/', '*', '-' or whitespace keeps its shape and is only right-trimmed.
 * This covers divider lines ("//----", "////"), doc-style "///" and text
 * that already has its space.
 */
@ExtensionImpl
public class HaxeLineCommentPostFormatProcessor extends HaxeTextPostFormatProcessor {

  @Override
  protected boolean enabled(CodeStyleValues settings) {
    return settings.get(HaxeCodeStyle.ADD_LINE_COMMENT_SPACE);
  }

  @Override
  protected boolean handles(ASTNode node) {
    return node.getElementType() == MSL_COMMENT;
  }

  @Override
  protected List<Replacement> replacements(List<ASTNode> comments, Pass pass) {
    List<Replacement> replacements = new ArrayList<>();
    for (ASTNode comment : comments) {
      if (!pass.editable(comment)) continue;
      String text = comment.getText();
      String normalized = normalizedLineComment(text);
      if (!normalized.equals(text)) {
        replacements.add(new Replacement(comment, normalized));
      }
    }
    return replacements;
  }

  private static String normalizedLineComment(String text) {
    if (!text.startsWith("//")) return text;
    String content = text.substring(2);
    if (keepsShape(content)) {
      return "//" + content.stripTrailing();
    }
    // haxe-formatter right-trims every line afterwards, so an empty comment stays "//"
    String stripped = content.strip();
    return stripped.isEmpty() ? "//" : "// " + stripped;
  }

  /** Whether the comment content keeps its shape: a divider, extra slashes or text that already starts with whitespace. */
  private static boolean keepsShape(String content) {
    if (content.isEmpty()) return false;
    char first = content.charAt(0);
    return first == '/' || first == '*' || first == '-' || Character.isWhitespace(first);
  }
}
