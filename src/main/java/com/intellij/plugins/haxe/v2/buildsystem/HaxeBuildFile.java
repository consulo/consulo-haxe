package com.intellij.plugins.haxe.v2.buildsystem;

import consulo.virtualFileSystem.VirtualFile;

/**
 * A build/project file discovered in a module, shown as a tree node in the Haxe tool window.
 */
public record HaxeBuildFile(VirtualFile file, HaxeBuildFileType type) {
}
