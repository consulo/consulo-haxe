package com.intellij.plugins.haxe.v2.diagram;

import consulo.diagram.DiagramNode;
import consulo.diagram.DiagramProvider;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.image.Image;
import consulo.util.dataholder.UserDataHolderBase;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryGraph;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryGraph.Library;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Objects;

/**
 * One box: a file (the root build file, an included hxml or a library's
 * include file) or a library. A library's icon and tooltip are
 * read from the sync's graph when asked for, never stored: a refresh keeps
 * the node objects that stand for the same element so that the layout
 * survives, and state stored in them would survive the refresh with them.
 * Two nodes are the same when they stand for the same element.
 */
final class HaxeLibraryDiagramNode extends UserDataHolderBase implements DiagramNode<HaxeLibraryDiagramElement> {

  private final DiagramProvider<HaxeLibraryDiagramElement> provider;
  private final HaxeLibraryGraph graph;
  private final HaxeLibraryDiagramElement element;

  HaxeLibraryDiagramNode(DiagramProvider<HaxeLibraryDiagramElement> provider,
                         HaxeLibraryGraph graph,
                         HaxeLibraryDiagramElement element) {
    this.provider = provider;
    this.graph = graph;
    this.element = element;
  }

  @Override
  public HaxeLibraryDiagramElement getIdentifyingElement() {
    return element;
  }

  public DiagramProvider<HaxeLibraryDiagramElement> getProvider() {
    return provider;
  }

  // Consulo: the node names its box itself (upstream's element manager title)
  @Override
  public @Nullable String getName() {
    String title = provider.getElementManager().getElementTitle(element);
    return title != null ? title : FileUtil.toSystemIndependentName(element.key()).replaceAll(".*/", "");
  }

  public @Nullable String getTooltip() {
    if (element.isBuildFile()) return element.key();
    Library library = graph.library(element.key());
    if (library == null) return HaxeBundle.message("haxe.library.diagram.tooltip.unresolved", element.key());
    return library.version() == null ? element.key() : element.key() + " " + library.version();
  }

  @Override
  public @Nullable Image getIcon() {
    if (element.isBuildFile()) return PlatformIconGroup.nodesModule();
    return graph.library(element.key()) != null ? PlatformIconGroup.nodesPplib() : PlatformIconGroup.generalWarning();
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof HaxeLibraryDiagramNode node && sameElement(node.element);
  }

  @Override
  public int hashCode() {
    return Objects.hash(element.kind(), element.key().toLowerCase(Locale.ROOT));
  }

  private boolean sameElement(HaxeLibraryDiagramElement other) {
    return element.kind() == other.kind() && element.key().equalsIgnoreCase(other.key());
  }
}
