package com.intellij.plugins.haxe.util;

import java.io.File;
import consulo.container.plugin.PluginManager;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Locates files shipped inside the plugin's installation directory.
 * PluginManagerCore.getPlugin is , so the plugin home is
 * derived from this class's own jar ({@code <plugin>/lib/<jar>}) instead.
 */
public final class HaxePluginPaths {

  private HaxePluginPaths() {
  }

  /** The plugin's installation directory, or null when it cannot be derived (exploded test classpath). */
  @Nullable
  public static Path pluginHome() {
    // Consulo: the plugin directory itself (its jars live under lib/)
    File home = PluginManager.getPluginPath(HaxePluginPaths.class);
    return home != null ? home.toPath() : null;
  }

  /** A file shipped under the plugin directory, or null when the plugin home cannot be derived or the file is missing. */
  @Nullable
  public static Path bundledFile(String relativePath) {
    Path home = pluginHome();
    Path file = home != null ? home.resolve(relativePath) : null;
    return file != null && Files.isRegularFile(file) ? file : null;
  }
}
