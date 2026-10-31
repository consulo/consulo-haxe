package com.intellij.plugins.haxe.execution.console;

import com.intellij.execution.filters.Filter;
import consulo.execution.ui.console.HyperlinkInfo;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

/**
 * Links the {@code path line N} span of a Haxe stack frame to the file. Serves
 * the run console and the Analyze Stack Trace dialog alike.
 */
public final class HaxeStackTraceFilter implements Filter {

  private final Project project;
  private final GlobalSearchScope scope;

  public HaxeStackTraceFilter(Project project, GlobalSearchScope scope) {
    this.project = project;
    this.scope = scope;
  }

  @Override
  public @Nullable Result applyFilter(String text, int entireLength) {
    HaxeStackFrameLine frame = HaxeStackFrameLine.parse(text);
    if (frame == null) return null;
    VirtualFile file = HaxeStackFrameFiles.find(project, scope, frame.path());
    if (file == null) return null;
    HyperlinkInfo target = HaxeConsoleLinks.target(project, file, Math.max(0, frame.line() - 1), 0);
    return HaxeConsoleLinks.lineSpan(text, entireLength, frame.pathStart(), frame.lineEnd(), target);
  }
}
