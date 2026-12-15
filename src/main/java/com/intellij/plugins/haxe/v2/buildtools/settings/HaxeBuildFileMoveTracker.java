package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.project.Project;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import consulo.virtualFileSystem.event.VFileMoveEvent;
import consulo.virtualFileSystem.event.VFilePropertyChangeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps every store entry keyed by a file path with its file when it, or a
 * folder above it, moves or is renamed (run configurations keep theirs in a
 * tracker of their own, built on {@link #movesIn}).
 * <p>
 * Consulo: VFS events are application-level - dispatched per open project by {@link com.intellij.plugins.haxe.v2.HaxeProjectBulkFileListener}.
 */
public final class HaxeBuildFileMoveTracker implements BulkFileListener {

  /** A file or folder renamed or moved: every stored path at or below {@code oldPath} now lives at or below {@code newPath}. */
  public record Move(String oldPath, String newPath) {
  }

  private final Project project;

  public HaxeBuildFileMoveTracker(Project project) {
    this.project = project;
  }

  @Override
  public void after(List<? extends VFileEvent> events) {
    if (project.isDisposed()) return;
    boolean changed = false;
    for (Move move : movesIn(events)) {
      changed |= moveStored(move.oldPath(), move.newPath());
    }
    if (changed) {
      HaxeBuildSettingsListener.Events.publisher(project).buildFilesChanged();
    }
  }

  /** The moves among VFS events: a move event, or a property change that is a rename. */
  public static List<Move> movesIn(List<? extends VFileEvent> events) {
    List<Move> moves = new ArrayList<>();
    for (VFileEvent event : events) {
      switch (event) {
        case VFileMoveEvent move -> moves.add(new Move(move.getOldPath(), move.getNewPath()));
        case VFilePropertyChangeEvent change when change.isRename() -> moves.add(new Move(change.getOldPath(), change.getNewPath()));
        default -> { }
      }
    }
    return moves;
  }

  private boolean moveStored(String oldPath, String newPath) {
    boolean changed = HaxeCustomActionsStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeTargetSelectionStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeSectionSelectionStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeWorkDirectoryStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeBuildFilesStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeActiveBuildFileStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeEnvironmentStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeIdeOverridesStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeTestsBuildFileStore.getInstance(project).moveFile(oldPath, newPath);
    changed |= HaxeResolveContextStore.getInstance(project).moveFile(oldPath, newPath);
    return changed;
  }
}
