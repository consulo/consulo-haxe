package com.intellij.plugins.haxe.v2.buildtools.libraries;

import consulo.component.extension.ExtensionPointName;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import org.jspecify.annotations.Nullable;

/**
 * Opens the library dependency diagram of a build file. The one
 * implementation is registered by the optional descriptor that needs the
 * Diagrams plugin, so an absent extension means the diagram cannot be shown
 * and the entries offering it stay hidden.
 */
public interface HaxeLibraryDiagramOpener {

  ExtensionPointName<HaxeLibraryDiagramOpener> EP_NAME = ExtensionPointName.create("com.intellij.plugins.haxe.libraryDiagramOpener");

  /** The opener when the Diagrams plugin is present, else null. */
  @Nullable
  static HaxeLibraryDiagramOpener available() {
    return EP_NAME.getExtensionList().stream().findFirst().orElse(null);
  }

  void open(Project project, HaxeBuildFile buildFile);
}
