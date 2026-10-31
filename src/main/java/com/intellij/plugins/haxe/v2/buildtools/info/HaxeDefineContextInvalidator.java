package com.intellij.plugins.haxe.v2.buildtools.info;

import consulo.disposer.Disposable;
import consulo.application.ApplicationManager;
import consulo.ui.ModalityState;
import consulo.application.ReadAction;
import consulo.fileEditor.FileEditorManager;
import consulo.project.Project;
import consulo.module.content.PushedFilePropertiesUpdater;
import consulo.project.startup.StartupManager;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubableFileService;
import com.intellij.plugins.haxe.v2.buildtools.context.HaxeResolveContext;
import com.intellij.plugins.haxe.v2.buildtools.context.HaxeResolveContexts;
import consulo.virtualFileSystem.internal.FileContentUtilCore;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.language.psi.stub.FileBasedIndex;
import java.util.concurrent.TimeUnit;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Re-indexes and reparses the haxe files whose parse depends on the define
 * context - those containing conditional compilation - after a define set
 * changed. Files without it parse the same under every define set and are
 * left alone. Keeps no state, so two projects sharing libraries never see
 * each other's: each request scans the conditional files, project and
 * library alike, and invalidates all of them, those lexed under given build
 * files, or a single file.
 */
@CustomLog
final class HaxeDefineContextInvalidator {

  /** Told the files of every invalidation; tests set it, since a reloaded tree alone does not prove one happened. */
  static volatile @Nullable Consumer<List<VirtualFile>> invalidationObserver;

  private HaxeDefineContextInvalidator() {
  }

  /** Every conditional file. Pooled thread. */
  static void invalidateConditionalFiles(Project project) {
    List<VirtualFile> conditionalFiles = collectConditionalFiles(project);
    invalidateFiles(project, conditionalFiles);
    if (log.isDebugEnabled()) {
      log.debug("define context: " + conditionalFiles.size() + " conditional haxe files invalidated");
    }
  }

  /** The conditional files lexed under one of the build files; the others keep their trees. Pooled thread. */
  static void invalidateConditionalFilesOf(Project project, Set<String> buildFilePaths) {
    List<VirtualFile> conditionalFiles = collectConditionalFiles(project);
    List<VirtualFile> files = ReadAction.nonBlocking(() -> inContextOf(project, conditionalFiles, buildFilePaths))
      .expireWith(HaxeDefineContextService.getInstance(project))
      .executeSynchronously();
    invalidateFiles(project, files);
    if (log.isDebugEnabled()) {
      log.debug("define context: " + files.size() + " conditional haxe files of " + buildFilePaths.size() + " builds invalidated");
    }
  }

  /** The files whose resolve context is one of the build files. Call in a read action. */
  static List<VirtualFile> inContextOf(Project project, List<VirtualFile> files, Set<String> buildFilePaths) {
    HaxeResolveContexts contexts = HaxeResolveContexts.getInstance(project);
    return files.stream()
      .filter(file -> isInContextOf(contexts, file, buildFilePaths))
      .toList();
  }

  private static boolean isInContextOf(HaxeResolveContexts contexts, VirtualFile file, Set<String> buildFilePaths) {
    HaxeResolveContext context = contexts.contextFor(file);
    return context != null && buildFilePaths.contains(context.path());
  }

  /** One file's context changed (pin, unpin, navigation): that file alone is re-indexed and, when open, reparsed. Any thread. */
  static void invalidateFile(Project project, VirtualFile file) {
    AppExecutorUtil.getAppExecutorService().execute(() -> invalidateFiles(project, List.of(file)));
  }

  /**
   * Pooled thread only: the index request must not run under the EDT's read
   * action. The platform's per-file invalidation re-indexes in the background
   * and reloads only loaded PSI; open editors also get a forced reparse, the
   * one event that rebuilds their highlighting lexer. While the project is
   * still opening, restored editors run queued events inside read actions,
   * where the invalidation is not write-safe, so the request retries every
   * second until startup has passed.
   */
  private static void invalidateFiles(Project project, List<VirtualFile> files) {
    if (project.isDisposed()) return;
    if (!StartupManager.getInstance(project).postStartupActivityPassed()) {
      AppExecutorUtil.getAppScheduledExecutorService().schedule(() -> invalidateFiles(project, files), 1, TimeUnit.SECONDS);
      return;
    }
    Consumer<List<VirtualFile>> observer = invalidationObserver;
    if (observer != null) observer.accept(files);
    PushedFilePropertiesUpdater updater = PushedFilePropertiesUpdater.getInstance(project);
    Disposable expiry = HaxeDefineContextService.getInstance(project);
    for (VirtualFile file : files) {
      ReadAction.nonBlocking(() -> invalidate(updater, file))
        .expireWith(expiry)
        .executeSynchronously();
    }
    Runnable reparseOpenEditors = () -> reparseOpenEditors(project, files);
    ApplicationManager.getApplication().invokeLater(reparseOpenEditors, ModalityState.nonModal(), project.getDisposed());
  }

  /** Walks the indexable files without a lock — this is where an uncached stubable flag reads its file. */
  private static List<VirtualFile> collectConditionalFiles(Project project) {
    List<VirtualFile> conditionalFiles = new ArrayList<>();
    FileBasedIndex.getInstance().iterateIndexableFiles(file -> {
      if (isHaxeFile(file) && !HaxeStubableFileService.isStubable(file)) conditionalFiles.add(file);
      return true;
    }, project, null);
    return conditionalFiles;
  }

  /**
   * Idempotent, so a cancelled and retried read action is safe. Returns
   * Void so the lambda binds the Callable overload of nonBlocking (the
   * Runnable one is deprecated).
   */
  @Nullable
  private static Void invalidate(PushedFilePropertiesUpdater updater, VirtualFile file) {
    if (file.isValid()) {
      updater.filePropertiesChanged(file, HaxeDefineContextInvalidator::isHaxeFile);
    }
    return null;
  }

  private static void reparseOpenEditors(Project project, List<VirtualFile> conditionalFiles) {
    Set<VirtualFile> conditional = new HashSet<>(conditionalFiles);
    VirtualFile[] openFiles = FileEditorManager.getInstance(project).getOpenFiles();
    List<VirtualFile> openConditionalFiles = Arrays.stream(openFiles).filter(conditional::contains).toList();
    if (!openConditionalFiles.isEmpty()) {
      FileContentUtilCore.reparseFiles(openConditionalFiles);
    }
  }

  private static boolean isHaxeFile(VirtualFile file) {
    return file.getFileType() == HaxeFileType.INSTANCE;
  }
}
