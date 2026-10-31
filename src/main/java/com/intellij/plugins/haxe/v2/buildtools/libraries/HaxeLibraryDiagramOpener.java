package com.intellij.plugins.haxe.v2.buildtools.libraries;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ExtensionAPI;
import consulo.application.Application;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import org.jspecify.annotations.Nullable;

/**
 * Opens the library dependency diagram of a build file. The one
 * implementation is registered by the optional descriptor that needs the
 * Diagrams plugin, so an absent extension means the diagram cannot be shown
 * and the entries offering it stay hidden.
 */
// Consulo: extension points are declared by the interface itself
@ExtensionAPI(ComponentScope.APPLICATION)
public interface HaxeLibraryDiagramOpener {

  /** The opener when the Diagrams plugin is present, else null. */
  @Nullable
  static HaxeLibraryDiagramOpener available() {
    return Application.get().getExtensionList(HaxeLibraryDiagramOpener.class).stream().findFirst().orElse(null);
  }

  void open(Project project, HaxeBuildFile buildFile);
}
