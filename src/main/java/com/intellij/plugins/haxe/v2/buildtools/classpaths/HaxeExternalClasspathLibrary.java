package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.application.AllIcons;
import consulo.navigation.ItemPresentation;
import com.intellij.openapi.roots.JavaSyntheticLibrary;
import com.intellij.openapi.roots.SyntheticLibrary;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;

import javax.swing.Icon;
import java.util.List;
import java.util.Set;
import consulo.localize.LocalizeValue;
import consulo.ui.image.Image;

/**
 * One external classpath folder outside every module, shown under External
 * Libraries. It extends {@link JavaSyntheticLibrary}, not
 * {@link SyntheticLibrary}: the platform registers a synthetic library's
 * folders as package roots only for that type, and the Haxe package model
 * finds packages through the package index, so the package part of
 * {@code import pack.Type} would otherwise stay unresolved.
 */
final class HaxeExternalClasspathLibrary extends JavaSyntheticLibrary implements ItemPresentation {

  private final VirtualFile directory;

  HaxeExternalClasspathLibrary(VirtualFile directory) {
    super("haxe-classpath:" + directory.getPath(), List.of(directory), List.of(), Set.of());
    this.directory = directory;
  }

  @Override
  public LocalizeValue getPresentableText() {
    return LocalizeValue.ofNullable(HaxeBundle.message("haxe.library.external.classpath", directory.getPresentableUrl()));
  }

  @Override
  public @Nullable Image getIcon() {
    return AllIcons.Nodes.PpLibFolder;
  }
}
