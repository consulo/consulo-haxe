package com.intellij.plugins.haxe.ide.completion;

import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.language.editor.AutoPopupController;
import consulo.language.editor.action.TypedHandlerDelegate;
import consulo.language.editor.completion.lookup.LookupEx;
import consulo.language.editor.completion.lookup.LookupManager;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.ONEW;

/**
 * More or less a copy of CompletionAutoPopupHandler but allows "$" (macros) and "#" (preprocessor).
 *
 * Consulo: the platform's CompletionAutoPopupHandler lives in ide-impl, so this is a TypedHandlerDelegate ordered
 * before it (id "completionAutoPopup") that only answers for Haxe and HXML files.
 */
@CustomLog
@ExtensionImpl(id = "haxeCompletionAutoPopup", order = "before completionAutoPopup")
public class HaxeCompletionAutoPopupHandler extends TypedHandlerDelegate {
  @Override
  public Result checkAutoPopup(char charTyped, final Project project, final Editor editor, final PsiFile file) {
    LookupEx lookup = LookupManager.getActiveLookup(editor);
    if(file instanceof HaxeFile) {
      return handleHaxeFile(charTyped, project, editor, lookup);
    }else if(file instanceof HXMLFile) {
      return handleHxmlFile(charTyped, project, editor, lookup);
    }
    return Result.CONTINUE;
  }

  private static Result handleHxmlFile(char charTyped, Project project, Editor editor, @Nullable LookupEx lookup) {
    if (log.isDebugEnabled()) {
      log.debug("checkAutoPopup: character=" + charTyped + ";");
      log.debug("lookup=" + lookup);
    }

    if (lookup != null) {
      if (editor.getSelectionModel().hasSelection()) {
        lookup.performGuardedChange(() -> EditorModificationUtil.deleteSelectedText(editor));
      }
      return Result.STOP;
    }
    if (Character.isSpaceChar(charTyped)) {
      int offset = editor.getCaretModel().getOffset();
      if (StringUtil.endsWith(editor.getDocument().getImmutableCharSequence(), 0, offset, ONEW.toString())) {
        AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
        return Result.STOP;
      }
    }

    if (Character.isLetterOrDigit(charTyped) || charTyped == '-') {
      // TODO Consulo platform: CompletionPhase.EmptyAutoPopup#allowsSkippingNewAutoPopup is internal (ide-impl),
      //  so an empty auto-popup is never skipped here
      AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
      return Result.STOP;
    }
    return Result.CONTINUE;
  }

  private static Result handleHaxeFile(char charTyped, Project project, Editor editor, @Nullable LookupEx lookup) {
    if (log.isDebugEnabled()) {
      log.debug("checkAutoPopup: character=" + charTyped + ";");
      log.debug("lookup=" + lookup);
    }

    if (lookup != null) {
      if (editor.getSelectionModel().hasSelection()) {
        lookup.performGuardedChange(() -> EditorModificationUtil.deleteSelectedText(editor));
      }
      return Result.STOP;
    }
    if (Character.isSpaceChar(charTyped)) {
      int offset = editor.getCaretModel().getOffset();
      if (StringUtil.endsWith(editor.getDocument().getImmutableCharSequence(), 0, offset, ONEW.toString())) {
        AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
        return Result.STOP;
      }
    }

    if (Character.isLetterOrDigit(charTyped) || charTyped == '_' || charTyped == '$' || charTyped == '#') {
      // TODO Consulo platform: CompletionPhase.EmptyAutoPopup#allowsSkippingNewAutoPopup is internal (ide-impl),
      //  so an empty auto-popup is never skipped here
      AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
      return Result.STOP;
    }
    return Result.CONTINUE;
  }

}
