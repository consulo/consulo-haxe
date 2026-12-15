package com.intellij.plugins.haxe.v2.diagram;

import consulo.application.Application;
import consulo.diagram.DiagramDataModel;
import consulo.diagram.DiagramEdge;
import consulo.diagram.DiagramNode;
import consulo.diagram.DiagramProvider;
import consulo.diagram.DiagramRelationshipInfo;
import consulo.diagram.DiagramRelationshipInfoAdapter;
import consulo.diagram.presentation.DiagramArrow;
import consulo.diagram.presentation.DiagramLineType;
import consulo.project.Project;
import consulo.ui.ModalityState;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeDefine;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeLibDependency;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo;
import com.intellij.plugins.haxe.v2.buildsystem.HxmlIncludeTree;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryGraph;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryHierarchy;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibrarySync;
import com.intellij.plugins.haxe.v2.diagram.HaxeLibraryDiagramElement.Define;
import com.intellij.plugins.haxe.v2.diagram.HaxeLibraryIncludeFiles.LibraryInclude;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The nodes and edges of one build file's project diagram, built from the
 * build file and the sync's graph: the build file, dashed
 * arrows to the hxml files it includes, arrows from each file to the
 * libraries its own lines declare (labelled with a pinned version), and from
 * each library to what it requires (labelled with the required version when
 * one is pinned). Each library gets a dashed arrow to the files it adds to
 * the build: its extraParams.hxml for every build, and its include file for a
 * build whose tool merges the libraries' include files (lime, nme). Such a
 * file lists the defines the build takes from it and points on to the
 * libraries it brings in ({@link HaxeLibraryIncludeFiles}). Rooted at a library instead,
 * the model shows that library and what it requires.
 * {@link HxmlIncludeTree} and {@link HaxeLibraryHierarchy} do the walking,
 * each with its loop guard.
 * <p>
 * The graph is empty until the first sync of the session lands, so a diagram
 * built before that asks for a sync.
 * <p>
 * Consulo: the platform's diagram editor builds a model in a background read
 * action (smart mode) each time it (re)opens, so the walk happens once, in
 * the constructor.
 */
// TODO Consulo platform: no public API to refresh an open diagram editor
// (upstream refreshed it when a library sync landed); reopening the diagram shows the new sync
@CustomLog
final class HaxeLibraryDiagramDataModel extends DiagramDataModel<HaxeLibraryDiagramElement> {

  private static final String DECLARES = "DECLARES";
  private static final String REQUIRES = "REQUIRES";
  private static final DiagramRelationshipInfo INCLUDES = relationship("INCLUDES", DiagramLineType.DASHED, null);

  /** What one build reads under the read lock: the root's include tree (null for a library root), the library walk and the libraries' include files. */
  private record Sources(@Nullable HxmlIncludeTree tree, HaxeLibraryHierarchy hierarchy, List<LibraryInclude> includes) {
  }

  private final Project project;
  private final DiagramProvider<HaxeLibraryDiagramElement> provider;
  private final HaxeLibraryDiagramElementManager elementManager;
  private final @Nullable HaxeLibraryDiagramElement root;
  private final HaxeLibraryGraph graph;
  private final AtomicBoolean syncRequested = new AtomicBoolean();
  private final Map<String, HaxeLibraryDiagramNode> nodes = new LinkedHashMap<>();
  private final List<DiagramEdge<HaxeLibraryDiagramElement>> edges = new ArrayList<>();
  /** By node key: the defines each file's box lists, read with the sources so drawing a box reads no file. */
  private final Map<String, List<Define>> fileDefines = new LinkedHashMap<>();

  HaxeLibraryDiagramDataModel(Project project,
                              DiagramProvider<HaxeLibraryDiagramElement> provider,
                              HaxeLibraryDiagramElementManager elementManager,
                              @Nullable HaxeLibraryDiagramElement root) {
    this.project = project;
    this.provider = provider;
    this.elementManager = elementManager;
    this.root = root;
    this.graph = HaxeLibraryGraph.getInstance(project);
    refreshDataModel();
    elementManager.modelOpened(this);
  }

  Project getProject() {
    return project;
  }

  /** A diagram built before the first sync of the session asks for one, once. */
  private void requestSyncIfNeverSynced() {
    if (graph.hasSynced() || !syncRequested.compareAndSet(false, true)) return;
    Application.get().invokeLater(() -> HaxeLibrarySync.sync(project, null), ModalityState.nonModal(), project.getDisposed());
  }

  @Override
  @SuppressWarnings("unchecked")
  public Collection<DiagramNode<HaxeLibraryDiagramElement>> getNodes() {
    return (Collection<DiagramNode<HaxeLibraryDiagramElement>>)(Collection<?>)nodes.values();
  }

  @Override
  public Collection<DiagramEdge<HaxeLibraryDiagramElement>> getEdges() {
    return edges;
  }

  @Override
  public DiagramNode<HaxeLibraryDiagramElement> getSourceNode(DiagramEdge<HaxeLibraryDiagramElement> edge) {
    return edge.getSource();
  }

  @Override
  public DiagramNode<HaxeLibraryDiagramElement> getTargetNode(DiagramEdge<HaxeLibraryDiagramElement> edge) {
    return edge.getTarget();
  }

  @Override
  public String getNodeName(DiagramNode<HaxeLibraryDiagramElement> node) {
    return node.getIdentifyingElement().key();
  }

  /** The arrow's own label (a pinned version) is the only text it carries. */
  @Override
  public String getEdgeName(DiagramEdge<HaxeLibraryDiagramElement> edge) {
    String label = edge.getRelationship().getLabel();
    return label == null ? "" : label;
  }

  @Override
  public @Nullable DiagramEdge<HaxeLibraryDiagramElement> createEdge(DiagramNode<HaxeLibraryDiagramElement> from,
                                                                     DiagramNode<HaxeLibraryDiagramElement> to) {
    return null;
  }

  @Override
  public void removeNode(DiagramNode<HaxeLibraryDiagramElement> node) {
    nodes.values().remove(node);
    edges.removeIf(edge -> edge.getSource().equals(node) || edge.getTarget().equals(node));
  }

  @Override
  public void removeEdge(DiagramEdge<HaxeLibraryDiagramElement> edge) {
    edges.remove(edge);
  }

  @Override
  public boolean hasElement(HaxeLibraryDiagramElement element) {
    return nodes.containsKey(nodeKey(element));
  }

  /** Nodes come from the walk alone; an element dropped onto the diagram is answered with its node when it is part of it. */
  @Override
  public @Nullable DiagramNode<HaxeLibraryDiagramElement> addElement(HaxeLibraryDiagramElement element) {
    return nodes.get(nodeKey(element));
  }

  /**
   * The defines a file's box lists - a build file's own, or the ones the build
   * takes from a library's file - or null for a library's box.
   */
  @Nullable
  List<Define> fileDefines(HaxeLibraryDiagramElement element) {
    return fileDefines.get(nodeKey(element));
  }

  /** The tooltip of the element's box; null when this model does not show the element. */
  @Nullable
  String tooltipOf(HaxeLibraryDiagramElement element) {
    HaxeLibraryDiagramNode node = nodes.get(nodeKey(element));
    return node == null ? null : node.getTooltip();
  }

  private void refreshDataModel() {
    nodes.clear();
    edges.clear();
    fileDefines.clear();
    if (root == null) return;
    Sources sources = HaxeReadActions.compute(this::sources);
    HaxeLibraryDiagramNode rootNode = addNode(root);
    for (String library : sources.hierarchy().nodes()) {
      HaxeLibraryDiagramElement element = HaxeLibraryDiagramElement.library(library);
      if (!nodeKey(element).equals(nodeKey(root))) {
        nodes.putIfAbsent(nodeKey(element), new HaxeLibraryDiagramNode(provider, graph, element));
      }
    }
    if (sources.tree() != null) {
      addFileEdges(sources.tree(), rootNode);
    }
    for (HaxeLibraryHierarchy.Edge requirement : sources.hierarchy().edges()) {
      HaxeLibraryDiagramNode from = nodes.get(nodeKey(HaxeLibraryDiagramElement.library(requirement.from())));
      if (from != null) addLibraryEdge(from, requirement.to(), REQUIRES, requirement.requiredVersion());
    }
    addLibraryIncludes(sources.includes());
    if (log.isDebugEnabled()) {
      log.debug("project diagram " + root.key() + ": " + nodes.size() + " nodes, " + edges.size() + " edges, synced=" + graph.hasSynced());
    }
    requestSyncIfNeverSynced();
  }

  private Sources sources() {
    HaxeLibraryDiagramElement root = this.root;
    assert root != null;
    if (!root.isBuildFile()) {
      return new Sources(null, HaxeLibraryHierarchy.of(graph, List.of(new HaxeLibDependency(root.key(), null))), List.of());
    }
    HxmlIncludeTree tree = HaxeLibraryDiagramSources.treeOf(project, root.key());
    List<HaxeLibDependency> declared = tree == null ? List.of() : tree.declaredLibraries();
    HaxeLibraryHierarchy hierarchy = HaxeLibraryHierarchy.of(graph, declared);
    return new Sources(tree, hierarchy, libraryIncludes(root, hierarchy));
  }

  /** The files the build's libraries add to it: extraParams.hxml always, include files when its tool merges them. Read action. */
  private List<LibraryInclude> libraryIncludes(HaxeLibraryDiagramElement root, HaxeLibraryHierarchy hierarchy) {
    HaxeBuildFileInfo mergingBuild = HaxeLibraryDiagramSources.mergingBuildInfo(project, root.key());
    return HaxeLibraryIncludeFiles.walk(hierarchy.nodes(), library -> HaxeLibraryDiagramSources.libraryRoot(graph, library), mergingBuild);
  }

  /** A dashed arrow from each library to each file it adds to the build, and arrows on to the libraries that file brings in. */
  private void addLibraryIncludes(List<LibraryInclude> includes) {
    for (LibraryInclude include : includes) {
      HaxeLibraryDiagramNode libraryNode = nodes.get(nodeKey(HaxeLibraryDiagramElement.library(include.library())));
      if (libraryNode == null) continue;
      HaxeLibraryDiagramElement includeElement = HaxeLibraryDiagramElement.buildFile(include.file().getPath());
      HaxeLibraryDiagramNode includeNode = addNode(includeElement);
      fileDefines.put(nodeKey(includeElement), definesOf(include.defines()));
      edges.add(new HaxeLibraryDiagramEdge(libraryNode, includeNode, INCLUDES));
      for (HaxeLibDependency declared : include.declares()) {
        addLibraryEdge(includeNode, declared.name(), DECLARES, declared.version());
      }
    }
  }

  /** Arrows from a file to the libraries its own lines declare, and a node plus a dashed arrow for every file it includes. */
  private void addFileEdges(HxmlIncludeTree tree, HaxeLibraryDiagramNode fileNode) {
    fileDefines.put(nodeKey(fileNode.getIdentifyingElement()), definesOf(tree.own().defines()));
    for (HaxeLibDependency declared : tree.own().libraries()) {
      addLibraryEdge(fileNode, declared.name(), DECLARES, declared.version());
    }
    for (HxmlIncludeTree include : tree.includes()) {
      HaxeLibraryDiagramNode includeNode = addNode(HaxeLibraryDiagramElement.buildFile(include.file().getPath()));
      edges.add(new HaxeLibraryDiagramEdge(fileNode, includeNode, INCLUDES));
      addFileEdges(include, includeNode);
    }
  }

  private HaxeLibraryDiagramNode addNode(HaxeLibraryDiagramElement element) {
    HaxeLibraryDiagramNode node = new HaxeLibraryDiagramNode(provider, graph, element);
    nodes.put(nodeKey(element), node);
    return node;
  }

  /** An arrow to the library of that name, which gets a node when the walk did not reach it; a pinned version labels the arrow. */
  private void addLibraryEdge(HaxeLibraryDiagramNode from,
                              String toLibrary,
                              String relationshipName,
                              @Nullable String pinnedVersion) {
    HaxeLibraryDiagramElement element = HaxeLibraryDiagramElement.library(toLibrary);
    HaxeLibraryDiagramNode to = nodes.get(nodeKey(element));
    if (to == null) to = addNode(element);
    edges.add(new HaxeLibraryDiagramEdge(from, to, relationship(relationshipName, DiagramLineType.SOLID, pinnedVersion)));
  }

  /** An arrow with a delta head, labelled when a version is pinned. */
  private static DiagramRelationshipInfo relationship(String name, DiagramLineType lineType, @Nullable String label) {
    return new DiagramRelationshipInfoAdapter(name, lineType, label) {
      @Override
      public @Nullable DiagramArrow getStartArrow() {
        return DiagramArrow.NONE;
      }

      @Override
      public DiagramArrow getEndArrow() {
        return DiagramArrow.DELTA;
      }
    };
  }

  private static List<Define> definesOf(List<HaxeDefine> defines) {
    return defines.stream()
      .map(define -> new Define(define.name(), define.value()))
      .toList();
  }

  private static String nodeKey(HaxeLibraryDiagramElement element) {
    return element.kind() + ":" + element.key().toLowerCase(Locale.ROOT);
  }

  @Override
  public void dispose() {
    elementManager.modelClosed(this);
  }
}
