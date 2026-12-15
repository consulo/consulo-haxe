package com.intellij.plugins.haxe.ide.lookup.indexed;

import consulo.language.editor.CodeInsightSettings;
import consulo.language.editor.completion.lookup.TailType;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.CompletionStyleUtil;
import consulo.language.editor.completion.lookup.ParenthesesInsertHandler;
import consulo.language.editor.completion.lookup.Lookup;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupItem;
import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CommonCodeStyleSettings;

public class HaxelookupInsertUtil {
   public  static PsiElement insertParentheses(InsertionContext context,
                                        LookupElement item,
                                        boolean hasParams,
                                        boolean forceClosingParenthesis) {
        Editor editor = context.getEditor();
        char completionChar = context.getCompletionChar();
        PsiFile file = context.getFile();

        TailType tailType = completionChar == '(' ? TailType.NONE :
                completionChar == ':' ? TailType.COND_EXPR_COLON :
                        LookupItem.handleCompletionChar(context.getEditor(), item, completionChar);
        boolean hasTail = tailType != TailType.NONE && tailType != TailType.UNKNOWN;
        boolean smart = completionChar == Lookup.COMPLETE_STATEMENT_SELECT_CHAR;

        if (completionChar == '(' || completionChar == '.' || completionChar == ',' || completionChar == ';' || completionChar == ':' || completionChar == ' ') {
            context.setAddCompletionChar(false);
        }

        if (hasTail) {
            hasParams = false;
        }
        boolean needRightParenth = forceClosingParenthesis ||
                !smart && (CodeInsightSettings.getInstance().AUTOINSERT_PAIR_BRACKET ||
                        !hasParams && completionChar != '(');

        context.commitDocument();

        CommonCodeStyleSettings styleSettings = CompletionStyleUtil.getCodeStyleSettings(context);
        PsiElement elementAt = file.findElementAt(context.getStartOffset());
        // Consulo: the Java method-reference / lambda checks of the JavaCompletionUtil original do not apply to Haxe PSI
        {
            boolean hasParameters = hasParams;
            boolean spaceBetweenParentheses = hasParams && styleSettings.SPACE_WITHIN_METHOD_CALL_PARENTHESES;
            new ParenthesesInsertHandler<>(styleSettings.SPACE_BEFORE_METHOD_CALL_PARENTHESES, spaceBetweenParentheses,
                    needRightParenth, styleSettings.METHOD_PARAMETERS_LPAREN_ON_NEXT_LINE) {
                @Override
                protected boolean placeCaretInsideParentheses(InsertionContext context1, LookupElement item1) {
                    return hasParameters;
                }
            }.handleInsert(context, item);
        }
        return elementAt;
    }
}
