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
package consulo.haxe.editor;

import consulo.codeEditor.Editor;
import consulo.codeEditor.EditorEx;
import consulo.codeEditor.HighlighterIterator;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.editor.CodeInsightSettings;

/**
 * Consulo: IntelliJ's {@code com.intellij.codeInsight.editorActions.TypedHandlerUtil} does not exist here; this is
 * {@code handleGenericGT} as consulo-java carries it (JavaTypedHandler#handleJavaGT).
 */
public final class TypedHandlerUtil {
    private TypedHandlerUtil() {
    }

    //need custom handler, since brace matcher cannot be used
    public static boolean handleGenericGT(Editor editor, IElementType lt, IElementType gt, TokenSet invalidInsideReference) {
        if (!CodeInsightSettings.getInstance().AUTOINSERT_PAIR_BRACKET) {
            return false;
        }

        int offset = editor.getCaretModel().getOffset();
        if (offset == editor.getDocument().getTextLength()) {
            return false;
        }

        HighlighterIterator iterator = ((EditorEx)editor).getHighlighter().createIterator(offset);
        if (iterator.getTokenType() != gt) {
            return false;
        }
        while (!iterator.atEnd() && !invalidInsideReference.contains((IElementType)iterator.getTokenType())) {
            iterator.advance();
        }

        if (!iterator.atEnd() && invalidInsideReference.contains((IElementType)iterator.getTokenType())) {
            iterator.retreat();
        }

        int balance = 0;
        while (!iterator.atEnd() && balance >= 0) {
            IElementType tokenType = (IElementType)iterator.getTokenType();
            if (tokenType == lt) {
                balance--;
            }
            else if (tokenType == gt) {
                balance++;
            }
            else if (invalidInsideReference.contains(tokenType)) {
                break;
            }

            iterator.retreat();
        }

        if (balance == 0) {
            EditorModificationUtil.moveCaretRelatively(editor, 1);
            return true;
        }

        return false;
    }
}
