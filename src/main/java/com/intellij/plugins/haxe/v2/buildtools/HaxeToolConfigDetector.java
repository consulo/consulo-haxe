package com.intellij.plugins.haxe.v2.buildtools;

import consulo.disposer.Disposable;
import consulo.application.ReadAction;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileDeleteEvent;
import consulo.virtualFileSystem.event.VFileEvent;
import consulo.virtualFileSystem.event.VFileMoveEvent;
import consulo.virtualFileSystem.event.VFilePropertyChangeEvent;
import consulo.util.io.PathUtil;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.util.collection.ContainerUtil;
import org.jspecify.annotations.Nullable;
import org.jetbrains.concurrency.CancellablePromise;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;
import consulo.util.concurrent.CancellablePromise;

/**
 * Per-project memo of {@link HaxeToolConfigs#findConfigDirectory}. An action's
 * update reads the memo and never searches itself: the first ask for a
 * directory answers "unknown" and starts the search on a pooled thread, so a
 * menu opens at once without the tool entries and carries them from the next
 * opening on. A tool config appearing, vanishing, moving or renamed, or a
 * directory renamed, moved or gone, drops every answer.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeToolConfigDetector implements Disposable {

  private static final Set<String> CONFIG_NAMES = Set.of(HaxeToolConfigs.CHECKSTYLE_CONFIG_NAME, HaxeToolConfigs.FORMATTER_CONFIG_NAME);
  private static final int AWAIT_TIMEOUT_MS = 10_000;

  /** One memo entry per directory and config name. */
  private record Lookup(String directoryUrl, String configName) {
  }

  private final Project project;
  private final Map<Lookup, Optional<VirtualFile>> answers = new ConcurrentHashMap<>();
  private final Map<Lookup, CancellablePromise<VirtualFile>> searches = new ConcurrentHashMap<>();

  public static HaxeToolConfigDetector getInstance(Project project) {
    return project.getService(HaxeToolConfigDetector.class);
  }

  @Inject
  public HaxeToolConfigDetector(Project project) {
    this.project = project;
    project.getMessageBus().connect(this).subscribe(VirtualFileManager.VFS_CHANGES, new BulkFileListener() {
      @Override
      public void after(List<? extends VFileEvent> events) {
        if (ContainerUtil.exists(events, HaxeToolConfigDetector::changesScope)) forget();
      }
    });
  }

  /**
   * The directory holding the config for the file when already detected; null
   * while the answer is unknown (the search then runs in the background) and
   * when no such directory exists.
   */
  @Nullable
  public VirtualFile knownConfigDirectory(VirtualFile file, String configName) {
    VirtualFile directory = file.isDirectory() ? file : file.getParent();
    if (directory == null) return null;
    Lookup lookup = new Lookup(directory.getUrl(), configName);
    Optional<VirtualFile> answer = answers.get(lookup);
    if (answer == null) {
      search(lookup, directory);
      return null;
    }
    return answer.filter(VirtualFile::isValid).orElse(null);
  }

  /** Waits for every running search; the memo then answers every directory asked so far. */
  public void awaitSearchesForTests() throws Exception {
    for (CancellablePromise<VirtualFile> search : List.copyOf(searches.values())) {
      search.blockingGet(AWAIT_TIMEOUT_MS);
    }
  }

  @Override
  public void dispose() {
    forget();
  }

  private void search(Lookup lookup, VirtualFile directory) {
    CancellablePromise<VirtualFile> running = searches.get(lookup);
    if (running != null && !running.isDone()) return;
    // memoized inside the read action: no VFS change (and so no forget()) can
    // slip between the search and its answer
    CancellablePromise<VirtualFile> search = ReadAction.nonBlocking(() -> {
        VirtualFile found = HaxeToolConfigs.findConfigDirectory(project, directory, lookup.configName());
        answers.put(lookup, Optional.ofNullable(found));
        return found;
      })
      .expireWith(this)
      .submit(AppExecutorUtil.getAppExecutorService());
    searches.put(lookup, search);
  }

  private void forget() {
    answers.clear();
    searches.clear();
  }

  /** A tool config appearing, vanishing, moving or renamed, or a directory renamed, moved or gone. */
  private static boolean changesScope(VFileEvent event) {
    if (CONFIG_NAMES.contains(PathUtil.getFileName(event.getPath()))) return true;
    return switch (event) {
      case VFileMoveEvent move -> move.getFile().isDirectory();
      case VFileDeleteEvent delete -> delete.getFile().isDirectory();
      case VFilePropertyChangeEvent change -> change.isRename()
                                              && (change.getFile().isDirectory() || CONFIG_NAMES.contains(change.getOldValue()));
      default -> false;
    };
  }
}
