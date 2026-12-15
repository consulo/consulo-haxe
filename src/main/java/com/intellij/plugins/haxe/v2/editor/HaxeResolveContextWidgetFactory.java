package com.intellij.plugins.haxe.v2.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.fileEditor.statusBar.StatusBarEditorBasedWidgetFactory;
import consulo.project.Project;
import consulo.project.ui.wm.StatusBarWidget;
import com.intellij.plugins.haxe.HaxeBundle;

/**
 * Registers {@link HaxeResolveContextWidget}; the widget hides itself for files no Haxe build contains.
 * <p>
 * Consulo: the extension id is the widget id (upstream: getId()).
 */
@ExtensionImpl(id = HaxeResolveContextWidget.ID, order = "after encodingWidget")
public final class HaxeResolveContextWidgetFactory extends StatusBarEditorBasedWidgetFactory {

  @Override
  public String getDisplayName() {
    return HaxeBundle.message("haxe.resolve.context.widget.name");
  }

  @Override
  public StatusBarWidget createWidget(Project project) {
    return new HaxeResolveContextWidget(project, this);
  }
}
