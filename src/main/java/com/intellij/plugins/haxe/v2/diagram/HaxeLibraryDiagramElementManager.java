package com.intellij.plugins.haxe.v2.diagram;

import consulo.diagram.AbstractDiagramElementManager;
import consulo.dataContext.DataContext;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.ex.SimpleColoredText;
import consulo.ui.ex.SimpleTextAttributes;
import consulo.ui.image.Image;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeDefine;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryGraph;
import com.intellij.plugins.haxe.v2.diagram.HaxeLibraryDiagramElement.Define;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * How the diagram presents an element: the root element comes out of the
 * opener's data context, a box is titled with the file or library name, and
 * its items are compiler defines - the ones a file's own lines declare, for a
 * library its {@code -D name=version} and the defines of its extraParams.hxml,
 * and for a library's include file the ones the build takes from it - which
 * the Defines category toggles.
 */
final class HaxeLibraryDiagramElementManager extends AbstractDiagramElementManager<HaxeLibraryDiagramElement> {

  /**
   * Consulo: the item callbacks get no diagram builder, so the open models
   * register here and the items come from the model showing the element.
   */
  private final Set<HaxeLibraryDiagramDataModel> openModels = new CopyOnWriteArraySet<>();

  void modelOpened(HaxeLibraryDiagramDataModel model) {
    openModels.add(model);
  }

  void modelClosed(HaxeLibraryDiagramDataModel model) {
    openModels.remove(model);
  }

  @Override
  public @Nullable HaxeLibraryDiagramElement findInDataContext(DataContext context) {
    return context.getData(HaxeLibraryDiagramElement.DATA_KEY);
  }

  @Override
  public boolean isAcceptableAsNode(Object element) {
    return element instanceof HaxeLibraryDiagramElement;
  }

  @Override
  public String getElementTitle(HaxeLibraryDiagramElement element) {
    if (!element.isBuildFile()) return element.key();
    String includeTitle = HaxeLibraryIncludeFiles.titleOf(element.key());
    // otherwise the file name: everything up to the last slash dropped
    return includeTitle != null ? includeTitle : FileUtil.toSystemIndependentName(element.key()).replaceAll(".*/", "");
  }

  /** Consulo: the platform asks the element manager, not the node, so a library's tooltip comes from its node here. */
  @Override
  public @Nullable String getNodeTooltip(HaxeLibraryDiagramElement element) {
    if (element.isBuildFile()) return element.key();
    for (HaxeLibraryDiagramDataModel model : openModels) {
      String tooltip = model.tooltipOf(element);
      if (tooltip != null) return tooltip;
    }
    return null;
  }

  @Override
  public Object [] getNodeItems(HaxeLibraryDiagramElement element) {
    for (HaxeLibraryDiagramDataModel model : openModels) {
      if (!model.hasElement(element)) continue;
      List<Define> fileDefines = model.fileDefines(element);
      if (fileDefines != null) return fileDefines.toArray();
      return libraryDefines(model.getProject(), element).toArray();
    }
    return new Object[0];
  }

  /** The defines a library contributes, from the last sync; none for a file the model has not read. */
  private static List<Define> libraryDefines(Project project, HaxeLibraryDiagramElement element) {
    List<Define> defines = new ArrayList<>();
    if (element.isBuildFile()) return defines;
    HaxeLibraryGraph.Library library = HaxeLibraryGraph.getInstance(project).library(element.key());
    if (library == null) return defines;
    defines.add(new Define(library.name(), library.version()));
    for (HaxeDefine define : library.extraDefines()) {
      defines.add(new Define(define.name(), define.value()));
    }
    return defines;
  }

  @Override
  public @Nullable SimpleColoredText getPresentableName(Object item) {
    if (!(item instanceof Define define)) return null;
    return new SimpleColoredText(define.name(), SimpleTextAttributes.REGULAR_ATTRIBUTES);
  }

  // Consulo: the define's value is the item's grayed type part
  @Override
  public @Nullable SimpleColoredText getPresentableType(Object item) {
    if (!(item instanceof Define define) || define.value() == null) return null;
    return new SimpleColoredText("=" + define.value(), SimpleTextAttributes.GRAYED_ATTRIBUTES);
  }

  @Override
  public @Nullable Image getNodeElementIcon(Object item) {
    return item instanceof Define ? PlatformIconGroup.nodesParameter() : null;
  }

  @Override
  public @Nullable String getElementDescription(HaxeLibraryDiagramElement element) {
    return null;
  }

  @Override
  public boolean canCollapse(HaxeLibraryDiagramElement element) {
    return false;
  }

  @Override
  public boolean isContainerFor(HaxeLibraryDiagramElement container, HaxeLibraryDiagramElement element) {
    return false;
  }
}
