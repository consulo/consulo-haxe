package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.document.Document;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.document.util.TextRange;

import static com.intellij.plugins.haxe.ide.completion.HaxeCompletionUtil.flushChanges;
import static com.intellij.plugins.haxe.ide.completion.HaxeCompletionUtil.reformatAndAdjustIndent;
import static com.intellij.plugins.haxe.ide.completion.KeywordCompletionData.*;

public class HaxeMacroCompletionUtil {

  public static LookupElement reificationLookupElement(MacroCompletionData data) {

    String displayName = data.getDisplayName();
    String displayDescription = data.getDisplayDescription();

    String templateValue = data.getTemplate();

    String template = templateValue != null ? templateValue : displayName;


    LookupElementBuilder builder = LookupElementBuilder.create(data.getKeyword(), template)
      .withBoldness(false)
      .withItemTextItalic(true)
      .withTypeText(displayDescription, true)
      .withPresentableText(displayName);

    builder = builder.withInsertHandler((context, item) -> {
      Editor editor = context.getEditor();
      Project project = editor.getProject();

      int caretOffset = template.lastIndexOf(CARET);
      String content = template.replaceAll(CARET, "");

      Document document = editor.getDocument();
      int startOffset = context.getStartOffset();
      document.replaceString(startOffset, context.getSelectionEndOffset(), content);

      if (caretOffset != -1) {
        TextRange range = new TextRange(startOffset, startOffset + content.length());
        int caret = startOffset + caretOffset;
        editor.getCaretModel().moveToOffset(caret);

        flushChanges(project, document);
        reformatAndAdjustIndent(context, range);
      }
    });


    return builder;
  }

}
