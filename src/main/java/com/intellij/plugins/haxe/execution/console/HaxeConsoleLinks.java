package com.intellij.plugins.haxe.execution.console;

import com.intellij.execution.filters.Filter;
import consulo.execution.ui.console.HyperlinkInfo;
import consulo.execution.ui.console.OpenFileHyperlinkInfo;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

/** The link a console filter answers with: a source position, and the span of one console line that opens it. */
final class HaxeConsoleLinks {

  private HaxeConsoleLinks() {
  }

  /** Opens {@code file} at the 0-based {@code documentLine} and {@code documentColumn}. */
  static HyperlinkInfo target(Project project, VirtualFile file, int documentLine, int documentColumn) {
    return new OpenFileHyperlinkInfo(project, file, documentLine, documentColumn);
  }

  /**
   * Links {@code [spanStart, spanEnd)} of the line {@code text} to
   * {@code target}. Result offsets are document-absolute; the line starts
   * {@code entireLength} minus its own length back.
   */
  static Filter.Result lineSpan(String text, int entireLength, int spanStart, int spanEnd, HyperlinkInfo target) {
    int lineStart = entireLength - text.length();
    return new Filter.Result(lineStart + spanStart, lineStart + spanEnd, target);
  }
}
