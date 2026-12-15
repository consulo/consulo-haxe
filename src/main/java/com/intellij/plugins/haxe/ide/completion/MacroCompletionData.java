package com.intellij.plugins.haxe.ide.completion;


import consulo.language.ast.IElementType;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor
public class MacroCompletionData {

  public static final String CARET = "<CARET>";

  IElementType keyword;
  String displayName;
  String displayDescription;
  String template;


  public static MacroCompletionData reificationData(IElementType keyword, String prefix, String description) {
    return new MacroCompletionData(keyword, prefix + "{...}", description, prefix + "{" + CARET + "}");
  }

  public static MacroCompletionData macroFunctionData(IElementType keyword, String prefix, String description) {
    return new MacroCompletionData(keyword, prefix + "(...)", description, prefix + "(" + CARET + ")");
  }
}
