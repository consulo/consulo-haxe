package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.annotation.HighlightSeverity;
import consulo.document.Document;
import consulo.codeEditor.Editor;
import consulo.document.FileDocumentManager;
import consulo.project.Project;
import consulo.document.util.TextRange;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.display.protocol.FileDiagnostics;
import com.intellij.plugins.haxe.display.protocol.Position;
import com.intellij.plugins.haxe.display.protocol.Range;
import consulo.language.psi.PsiFile;
import lombok.CustomLog;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;

/**
 * Last known diagnostics per file path, one map per PROJECT: a file open in
 * two projects must not render the other project's diagnostics, and one
 * project's cache clear must not wipe the others. Entries outlive the TTL
 * as the fallback for transient failures; the service is disposed with its
 * project.
 * <p>
 * Consulo: top-level - the component binding generator does not handle nested classes (was HaxeDiagnosticsFetcher.Cache)
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeDiagnosticsCache {
  final Map<String, HaxeDiagnosticsFetcher.CacheEntry> entries = new ConcurrentHashMap<>();

  static HaxeDiagnosticsCache getInstance(Project project) {
    return project.getService(HaxeDiagnosticsCache.class);
  }
}
