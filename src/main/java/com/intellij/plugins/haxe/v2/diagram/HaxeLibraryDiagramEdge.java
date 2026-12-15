package com.intellij.plugins.haxe.v2.diagram;

import consulo.diagram.DiagramEdge;
import consulo.diagram.DiagramNode;
import consulo.diagram.DiagramRelationshipInfo;

/** An arrow of the diagram. */
// Consulo: the platform API has no DiagramEdgeBase; the edge carries its parts itself
final class HaxeLibraryDiagramEdge implements DiagramEdge<HaxeLibraryDiagramElement> {

  private final DiagramNode<HaxeLibraryDiagramElement> source;
  private final DiagramNode<HaxeLibraryDiagramElement> target;
  private final DiagramRelationshipInfo relationship;

  HaxeLibraryDiagramEdge(DiagramNode<HaxeLibraryDiagramElement> source,
                         DiagramNode<HaxeLibraryDiagramElement> target,
                         DiagramRelationshipInfo relationship) {
    this.source = source;
    this.target = target;
    this.relationship = relationship;
  }

  @Override
  public DiagramNode<HaxeLibraryDiagramElement> getSource() {
    return source;
  }

  @Override
  public DiagramNode<HaxeLibraryDiagramElement> getTarget() {
    return target;
  }

  @Override
  public String getName() {
    return relationship.toString();
  }

  @Override
  public HaxeLibraryDiagramElement getIdentifyingElement() {
    return source.getIdentifyingElement();
  }

  @Override
  public DiagramRelationshipInfo getRelationship() {
    return relationship;
  }
}
