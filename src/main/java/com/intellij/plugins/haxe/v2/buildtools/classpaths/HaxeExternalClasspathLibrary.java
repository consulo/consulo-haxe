package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.application.AllIcons;
import consulo.navigation.ItemPresentation;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import org.jspecify.annotations.Nullable;

import java.util.List;
import consulo.localize.LocalizeValue;
import consulo.ui.image.Image;

/**
 * One external classpath folder outside every module.
 * <p>
 * Consulo: upstream extends IntelliJ {@code JavaSyntheticLibrary}, which Consulo does not have (see
 * {@link HaxeExternalClasspathLibraryProvider}); here it holds the folder, indexed through
 * {@link HaxeExternalClasspathLibraryProvider} and presented under External Libraries by
 * {@link HaxeExternalClasspathTreeStructureProvider}.
 */
final class HaxeExternalClasspathLibrary implements ItemPresentation {

  private final VirtualFile directory;

  HaxeExternalClasspathLibrary(VirtualFile directory) {
    this.directory = directory;
  }

  VirtualFile getDirectory() {
    return directory;
  }

  List<VirtualFile> getSourceRoots() {
    return List.of(directory);
  }

  @Override
  public LocalizeValue getPresentableText() {
    return HaxeBundle.messageValue("haxe.library.external.classpath", directory.getPresentableUrl());
  }

  @Override
  public @Nullable String getLocationString() {
    return null;
  }

  @Override
  public @Nullable Image getIcon() {
    return AllIcons.Nodes.PpLibFolder;
  }
}
