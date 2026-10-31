package com.intellij.plugins.haxe.v2.editor;

import consulo.project.Project;
import consulo.project.ui.wm.StatusBarWidget;
import consulo.ide.impl.idea.openapi.wm.impl.status.widget.StatusBarEditorBasedWidgetFactory;
import com.intellij.plugins.haxe.HaxeBundle;
import kotlinx.coroutines.CoroutineScope;
import consulo.fileEditor.statusBar.StatusBarEditorBasedWidgetFactory;
import consulo.util.concurrent.coroutine.CoroutineScope;

/** Registers {@link HaxeResolveContextWidget}; the widget hides itself for files no Haxe build contains. */
public final class HaxeResolveContextWidgetFactory extends StatusBarEditorBasedWidgetFactory {

  @Override
  public String getId() {
    return HaxeResolveContextWidget.ID;
  }

  @Override
  public String getDisplayName() {
    return HaxeBundle.message("haxe.resolve.context.widget.name");
  }

  @Override
  public StatusBarWidget createWidget(Project project, CoroutineScope scope) {
    return new HaxeResolveContextWidget(project, scope);
  }
}
