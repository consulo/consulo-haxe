package com.intellij.plugins.haxe.profiler.bridge.hints;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.ApplicationPropertiesComponent;
import consulo.logging.Logger;
import consulo.codeEditor.Editor;
import consulo.fileEditor.FileEditor;
import consulo.fileEditor.FileEditorManager;
import consulo.fileEditor.event.FileEditorManagerEvent;
import consulo.fileEditor.event.FileEditorManagerListener;
import consulo.fileEditor.TextEditor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeChartedProfilerData;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeSamplingProfilerData;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeTracyProfilerData;
import consulo.component.messagebus.MessageBusConnection;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Gutter time hints for Haxe sources, driven by the Haxe profiler
 * snapshots: when one opens in the profiler tool window, every open (and
 * later-opened) .hx editor whose file the capture touched gets a column of
 * rounded time chips ({@link HaxeLineChipGutter}), per function for tracy
 * captures (zones carry the function's declaration line) and per frame line
 * for sampled ones, red when a line's share of the session is high.
 * <p>
 * Consulo: the platform has no performance-hints listener; the Call Chart
 * view of a capture reports its opening and closing
 * ({@code HaxeCallChartViewProvider}), and the most recently opened capture
 * is the active one.
 */
@Singleton
@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
public class HaxeIuPerformanceHints {

  private static final Logger LOG = Logger.getInstance(HaxeIuPerformanceHints.class);
  private static final String HINTS_VISIBLE_PROPERTY = "haxe.profiler.hints.visible";

  /** One open profiler tab's data and the line times aggregated from it. */
  private record TabCapture(HaxeChartedProfilerData data, HaxeLineTimes lineTimes) {
  }

  private final Map<Object, TabCapture> byTab = new HashMap<>();
  private final Map<Project, HaxeLineTimes> activeByProject = new HashMap<>();
  private final Map<Project, MessageBusConnection> connections = new HashMap<>();
  private final Map<Editor, HaxeLineChipGutter.Installed> annotated = new WeakHashMap<>();

  /** The application's instance, for the views and the gutter show/hide action. */
  public static HaxeIuPerformanceHints getInstance() {
    return Application.get().getInstance(HaxeIuPerformanceHints.class);
  }

  /** The user's show/hide choice, kept across sessions and captures. */
  static boolean hintsVisible() {
    return ApplicationPropertiesComponent.getInstance().getBoolean(HINTS_VISIBLE_PROPERTY, true);
  }

  static void setHintsVisible(boolean visible) {
    ApplicationPropertiesComponent.getInstance().setValue(HINTS_VISIBLE_PROPERTY, visible, true);
  }

  /** A capture's view opened: its line times are aggregated in the background and become the project's active hints. */
  public void onProfilerDumpOpen(HaxeChartedProfilerData data, Project project, Object tab) {
    Application application = Application.get();
    application.executeOnPooledThread(() -> {
      HaxeLineTimes lineTimes = lineTimesOf(data, project);
      if (lineTimes == null) return;
      application.invokeLater(() -> {
        if (project.isDisposed()) return;
        byTab.put(tab, new TabCapture(data, lineTimes));
        activate(project, lineTimes);
      });
    });
  }

  /** A capture's view closed: its hints leave the editors when they were the active ones. */
  public void onProfilerDumpClosed(Project project, Object tab) {
    Application.get().invokeLater(() -> {
      TabCapture removed = byTab.remove(tab);
      if (removed != null && activeByProject.get(project) == removed.lineTimes()) {
        activeByProject.remove(project);
        clearAnnotations();
      }
    });
  }

  @Nullable
  private static HaxeLineTimes lineTimesOf(HaxeChartedProfilerData data, Project project) {
    try {
      if (data instanceof HaxeTracyProfilerData tracy) return HaxeLineTimes.fromStore(tracy.store());
      if (data instanceof HaxeSamplingProfilerData sampled) {
        // flash frames carry no positions - their symbols resolve to
        // project declarations instead (per-function chips, like tracy)
        return HaxeLineTimes.carriesPositions(sampled.snapshot())
               ? HaxeLineTimes.fromSnapshot(sampled.snapshot())
               : HaxeLineTimes.fromDeclarations(project, sampled.snapshot(), sampled.sourceFile());
      }
    }
    catch (IOException e) {
      LOG.warn("could not aggregate line times for the gutter hints", e);
    }
    return null;
  }

  /** Whether the active capture has times for this file — drives the gutter action's visibility. */
  boolean hasHintsFor(Project project, VirtualFile file) {
    HaxeLineTimes active = activeByProject.get(project);
    if (active == null) return false;
    Map<Integer, HaxeLineTimes.LineTime> lines = active.forEditorPath(file.getPath());
    return lines != null && !lines.isEmpty();
  }

  /** Re-applies the show/hide choice to every open editor of every project with an active capture. */
  void applyHintsVisibility() {
    clearAnnotations();
    if (!hintsVisible()) return;
    activeByProject.forEach((project, lineTimes) -> {
      if (!project.isDisposed()) annotateOpenEditors(project, lineTimes);
    });
  }

  private void activate(Project project, HaxeLineTimes lineTimes) {
    activeByProject.put(project, lineTimes);
    clearAnnotations();
    annotateOpenEditors(project, lineTimes);
    connections.computeIfAbsent(project, this::listenForNewEditors);
  }

  private void annotateOpenEditors(Project project, HaxeLineTimes lineTimes) {
    for (FileEditor fileEditor : FileEditorManager.getInstance(project).getAllEditors()) {
      if (fileEditor instanceof TextEditor textEditor) {
        annotate(textEditor.getEditor(), fileEditor.getFile(), lineTimes);
      }
    }
  }

  /** Editors opened while a capture is active get their column on open. */
  private MessageBusConnection listenForNewEditors(Project project) {
    MessageBusConnection connection = project.getMessageBus().connect();
    connection.subscribe(FileEditorManagerListener.class, new FileEditorManagerListener() {
      @Override
      public void selectionChanged(FileEditorManagerEvent event) {
        HaxeLineTimes active = activeByProject.get(project);
        if (active != null && event.getNewEditor() instanceof TextEditor textEditor && event.getNewFile() != null) {
          annotate(textEditor.getEditor(), event.getNewFile(), active);
        }
      }
    });
    return connection;
  }

  private void annotate(Editor editor, @Nullable VirtualFile file, HaxeLineTimes lineTimes) {
    if (!hintsVisible()) return;
    if (file == null || annotated.containsKey(editor)) return;
    Map<Integer, HaxeLineTimes.LineTime> lines = lineTimes.forEditorPath(file.getPath());
    if (lines == null || lines.isEmpty()) return;
    HaxeLineChipGutter.Installed installed =
      HaxeLineChipGutter.install(editor, lines, lineTimes.sessionUs(), this::hintsClosedFromGutter);
    if (installed != null) {
      annotated.put(editor, installed);
    }
  }

  /** The gutter's own "Close Annotations" removed a chip column — honor it as Hide Performance Hints. */
  private void hintsClosedFromGutter() {
    if (!hintsVisible()) return;
    setHintsVisible(false);
    applyHintsVisibility();
  }

  private void clearAnnotations() {
    annotated.forEach((editor, installed) -> {
      if (!editor.isDisposed()) {
        installed.uninstall(editor);
      }
    });
    annotated.clear();
  }
}
