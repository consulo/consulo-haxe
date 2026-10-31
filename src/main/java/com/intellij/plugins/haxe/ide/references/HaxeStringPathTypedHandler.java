package com.intellij.plugins.haxe.ide.references;

import consulo.language.editor.AutoPopupController;
import consulo.language.editor.action.TypedHandlerDelegate;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.language.psi.PsiFile;
import consulo.annotation.component.ExtensionImpl;

/**
 * Pops the completion list when {@code /} is typed inside a string literal —
 * a completed path segment makes its children suggestible. Everything after
 * the popup is normal completion; the FQN counterpart lives in
 * {@link HaxeStringQnameTypedHandler}.
 */
@ExtensionImpl
public class HaxeStringPathTypedHandler extends TypedHandlerDelegate {

  @Override
  public Result checkAutoPopup(char charTyped, Project project, Editor editor, PsiFile file) {
    if (charTyped != '/' || !(file instanceof HaxeFile)) return Result.CONTINUE;
    if (HaxeStringLiterals.literalAtCaret(file, editor.getCaretModel().getOffset()) == null) return Result.CONTINUE;
    AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
    return Result.STOP;
  }
}
