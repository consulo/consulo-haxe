package com.intellij.plugins.haxe.ide;

import consulo.language.editor.wolfAnalyzer.WolfFileProblemFilter;
import consulo.virtualFileSystem.fileType.FileTypeRegistry;
import consulo.util.lang.function.Condition;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.annotation.component.ExtensionImpl;

/**
 * Opts haxe files into {@code WolfTheProblemSolver} tracking: without this
 * filter the wolf ignores them entirely — daemon errors never wave the file
 * name in the Project view, and problems reported from external sources (the
 * compiler diagnostics marker) are silently dropped.
 */
@ExtensionImpl
public final class HaxeProblemFileHighlightFilter implements WolfFileProblemFilter {
  @Override
  public boolean isToBeHighlighted(VirtualFile virtualFile) {
    return FileTypeRegistry.getInstance().isFileOfType(virtualFile, HaxeFileType.INSTANCE);
  }
}
