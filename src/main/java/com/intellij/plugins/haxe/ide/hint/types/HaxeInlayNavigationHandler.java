package com.intellij.plugins.haxe.ide.hint.types;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.ReadAction;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.codeEditor.event.EditorMouseEvent;
import consulo.language.editor.inlay.InlayActionHandler;
import consulo.language.editor.inlay.InlayActionPayload;
import consulo.language.psi.PsiElement;
import consulo.navigation.Navigatable;
import consulo.navigation.NavigationRunner;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;

/**
 * Navigates to the type a type hint names.
 * Consulo: upstream used IntelliJ's PsiPointerInlayActionNavigationHandler; Consulo has no platform handler for
 * PsiPointerInlayActionPayload, so the Haxe hints bring their own.
 */
@ExtensionImpl
public class HaxeInlayNavigationHandler implements InlayActionHandler {
  public static final String HANDLER_ID = "haxe.psi.pointer.navigation";

  @Override
  public String getHandlerId() {
    return HANDLER_ID;
  }

  @Override
  @RequiredUIAccess
  public void handleClick(EditorMouseEvent e, InlayActionPayload payload) {
    Project project = e.getEditor().getProject();
    if (project == null || !(payload instanceof InlayActionPayload.PsiPointerInlayActionPayload pointerPayload)) return;

    AppExecutorUtil.getAppExecutorService().execute(() -> {
      PsiElement element = ReadAction.compute(() -> pointerPayload.getPointer().getElement());
      if (element instanceof Navigatable navigatable) {
        NavigationRunner.navigate(project, navigatable, true);
      }
    });
  }
}
