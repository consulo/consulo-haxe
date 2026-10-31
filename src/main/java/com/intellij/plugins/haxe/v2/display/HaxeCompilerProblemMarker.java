package com.intellij.plugins.haxe.v2.display;

import consulo.project.Project;
import consulo.module.content.ProjectFileIndex;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.display.protocol.DiagnosticSeverity;
import com.intellij.plugins.haxe.display.protocol.FileDiagnostics;
import com.intellij.plugins.haxe.util.HaxeExternalPaths;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerProblemMarks.Update;
import consulo.language.editor.wolfAnalyzer.WolfTheProblemSolver;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Marks the files in which the compiler reported errors, through
 * {@link WolfTheProblemSolver}: their names turn red in the Project view and
 * the editor tabs. The edited file is judged by its own diagnostics. Every
 * other project file is judged by the whole-project sweep, which lists only
 * the files the build reaches. {@link HaxeCompilerProblemMarks} keeps the
 * two kinds of evidence apart. Library files are never marked, since they
 * are not the user's to fix.
 *
 * TODO: a broken file the build never reaches gets no mark until it is
 *  opened; listing the module's sources in the sweep ({@code fileContents})
 *  would type them all.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeCompilerProblemMarker {

  /** The external-source identity of these marks, so clearing them never clears another source's. */
  private static final Object SOURCE = new Object();

  private final Project project;
  private final HaxeCompilerProblemMarks marks = new HaxeCompilerProblemMarks();

  @Inject
  public HaxeCompilerProblemMarker(Project project) {
    this.project = project;
  }

  public static HaxeCompilerProblemMarker getInstance(Project project) {
    return project.getService(HaxeCompilerProblemMarker.class);
  }

  /**
   * Applies one diagnostics pass: the edited file's own diagnostics and, when
   * the sweep answered, the whole-project sweep (null when it did not). Call
   * on a background thread.
   */
  public void updateFromDiagnostics(String editedFilePath,
                                    List<FileDiagnostics> editedFileResults,
                                    @Nullable List<FileDiagnostics> sweepResults) {
    String editedPath = FileUtil.toSystemIndependentName(editedFilePath);
    boolean editedBroken = brokenPaths(editedFileResults).contains(editedPath);
    Set<String> sweepBroken = sweepResults == null ? null : projectFilesAmong(brokenPaths(sweepResults));
    Update update = marks.apply(editedPath, editedBroken, sweepBroken);

    WolfTheProblemSolver problemSolver = WolfTheProblemSolver.getInstance(project);
    for (String path : update.clear()) {
      VirtualFile file = LocalFileSystem.getInstance().findFileByPath(path);
      if (file != null) problemSolver.clearProblemsFromExternalSource(file, SOURCE);
    }
    for (String path : update.report()) {
      VirtualFile file = LocalFileSystem.getInstance().findFileByPath(path);
      if (file != null) problemSolver.reportProblemsFromExternalSource(file, SOURCE);
    }
  }

  /** The files with error-severity entries, as system-independent paths; an entry naming no usable path is left out. */
  private static Set<String> brokenPaths(List<FileDiagnostics> results) {
    Set<String> broken = new HashSet<>();
    for (FileDiagnostics entry : results) {
      if (!hasErrorSeverity(entry) || HaxeExternalPaths.absolutePathOf(entry.file()) == null) continue;
      broken.add(FileUtil.toSystemIndependentName(entry.file()));
    }
    return broken;
  }

  private Set<String> projectFilesAmong(Set<String> paths) {
    Set<String> inProject = new HashSet<>();
    for (String path : paths) {
      VirtualFile file = LocalFileSystem.getInstance().findFileByPath(path);
      if (file == null || !file.isValid()) continue;
      boolean inContent = HaxeReadActions.compute(() -> ProjectFileIndex.getInstance(project).isInContent(file));
      if (inContent) inProject.add(file.getPath());
    }
    return inProject;
  }

  private static boolean hasErrorSeverity(FileDiagnostics entry) {
    for (Diagnostic diagnostic : entry.diagnostics()) {
      if (diagnostic.severity() == DiagnosticSeverity.ERROR) return true;
    }
    return false;
  }
}
