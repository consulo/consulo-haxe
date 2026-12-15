package com.intellij.plugins.haxe.v2.diagram;

import consulo.diagram.AbstractDiagramNodeContentManager;
import consulo.diagram.DiagramCategory;
import consulo.platform.base.icon.PlatformIconGroup;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.diagram.HaxeLibraryDiagramElement.Define;

/** The diagram's one toggle: Defines, listing each box's compiler defines; on by default. */
final class HaxeLibraryDiagramContentManager extends AbstractDiagramNodeContentManager {

  // Consulo: a category takes its name as text; the toggle's default comes from setEnabled
  static final DiagramCategory DEFINES =
    new DiagramCategory(HaxeBundle.message("haxe.library.diagram.category.defines"), PlatformIconGroup.nodesParameter());
  static final DiagramCategory[] CATEGORIES = {DEFINES};

  HaxeLibraryDiagramContentManager() {
    setEnabled(DEFINES, true);
  }

  @Override
  public DiagramCategory [] getContentCategories() {
    return CATEGORIES;
  }

  @Override
  public boolean isInCategory(Object item, DiagramCategory category) {
    return item instanceof Define && DEFINES.equals(category);
  }
}
