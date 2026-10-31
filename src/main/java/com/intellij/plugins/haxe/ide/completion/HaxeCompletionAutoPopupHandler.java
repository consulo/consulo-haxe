package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.AutoPopupController;
import consulo.ide.impl.idea.codeInsight.completion.CompletionPhase;
import consulo.ide.impl.idea.codeInsight.completion.impl.CompletionServiceImpl;
import consulo.ide.impl.idea.codeInsight.editorActions.CompletionAutoPopupHandler;
import consulo.language.editor.completion.lookup.LookupManager;
import consulo.ide.impl.idea.codeInsight.lookup.impl.LookupImpl;
import consulo.codeEditor.Editor;
import consulo.ide.impl.idea.openapi.editor.EditorModificationUtil;
import consulo.project.Project;
import consulo.document.util.TextRange;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.language.psi.PsiFile;
import lombok.CustomLog;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.ONEW;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.desktop.awt.codeInsight.lookup.LookupImpl;

/**
 * More or less a copy of CompletionAutoPopupHandler but allows "$" (macros) and "#" (preprocessor).
 */
@CustomLog
public class HaxeCompletionAutoPopupHandler extends CompletionAutoPopupHandler {
  @Override
  public Result checkAutoPopup(char charTyped, final Project project, final Editor editor, final PsiFile file) {
    LookupImpl lookup = (LookupImpl)LookupManager.getActiveLookup(editor);
    if(file instanceof HaxeFile) {
      return handleHaxeFile(charTyped, project, editor, lookup);
    }else if(file instanceof HXMLFile) {
      return handleHxmlFile(charTyped, project, editor, lookup);
    }
    return Result.CONTINUE;
  }

  private static Result handleHxmlFile(char charTyped, Project project, Editor editor, LookupImpl lookup) {
    CompletionPhase phase = CompletionServiceImpl.getCompletionPhase();

    if (log.isDebugEnabled()) {
      log.debug("checkAutoPopup: character=" + charTyped + ";");
      log.debug("phase=" + phase);
      log.debug("lookup=" + lookup);
      log.debug("currentCompletion=" + CompletionServiceImpl.getCompletionService().getCurrentCompletion());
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
      if (phase instanceof CompletionPhase.EmptyAutoPopup && ((CompletionPhase.EmptyAutoPopup) phase).allowsSkippingNewAutoPopup(editor, charTyped)) {
        return Result.CONTINUE;
      }

      AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
      return Result.STOP;
    }
    return Result.CONTINUE;
  }

  private static @Nullable Result handleHaxeFile(char charTyped, @NonNull Project project, @NonNull Editor editor, LookupImpl lookup) {
    CompletionPhase phase = CompletionServiceImpl.getCompletionPhase();

    if (log.isDebugEnabled()) {
      log.debug("checkAutoPopup: character=" + charTyped + ";");
      log.debug("phase=" + phase);
      log.debug("lookup=" + lookup);
      log.debug("currentCompletion=" + CompletionServiceImpl.getCompletionService().getCurrentCompletion());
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
      if (phase instanceof CompletionPhase.EmptyAutoPopup && ((CompletionPhase.EmptyAutoPopup) phase).allowsSkippingNewAutoPopup(editor, charTyped)) {
        return Result.CONTINUE;
      }

      AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
      return Result.STOP;
    }
    return Result.CONTINUE;
  }

}
