package com.intellij.plugins.haxe.v2.diagram;

import com.intellij.diagram.DiagramVfsResolver;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

/** Persists a diagram's root as its qualified name and brings it back on reopen. */
final class HaxeLibraryDiagramVfsResolver implements DiagramVfsResolver<HaxeLibraryDiagramElement> {

  @Override
  public String getQualifiedName(@Nullable HaxeLibraryDiagramElement element) {
    return element == null ? "" : element.qualifiedName();
  }

  @Override
  public @Nullable HaxeLibraryDiagramElement resolveElementByFQN(String qualifiedName, Project project) {
    return HaxeLibraryDiagramElement.fromQualifiedName(qualifiedName);
  }
}
