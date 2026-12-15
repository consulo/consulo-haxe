package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.Project;
import consulo.module.content.ProjectFileIndex;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileContentChangeEvent;
import consulo.virtualFileSystem.event.VFileCopyEvent;
import consulo.virtualFileSystem.event.VFileCreateEvent;
import consulo.virtualFileSystem.event.VFileDeleteEvent;
import consulo.virtualFileSystem.event.VFileEvent;
import consulo.virtualFileSystem.event.VFileMoveEvent;
import consulo.virtualFileSystem.event.VFilePropertyChangeEvent;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Turns file-system changes to build files into {@link HaxeBuildEventListener}
 * events: saved, created, copied, moved, renamed or deleted. Any project
 * file with a build-file extension counts, so a configuration file that a
 * build file includes does too. The IDE's own settings files are xml as
 * well and are left out, as are files outside the project's content.
 * <p>
 * Consulo: VFS events are application-level - dispatched per open project by {@link com.intellij.plugins.haxe.v2.HaxeProjectBulkFileListener}.
 */
public final class HaxeBuildFileChangeListener implements BulkFileListener {
  /** Where the IDE keeps its settings (workspace.xml, the plugin's stores), saved on the IDE's own schedule. */
  private static final String IDE_SETTINGS_FOLDER = "/.idea/";

  private final Project project;

  public HaxeBuildFileChangeListener(Project project) {
    this.project = project;
  }

  @Override
  public void after(List<? extends VFileEvent> events) {
    if (project.isDisposed()) return;
    HaxeBuildEventListener publisher = HaxeBuildEventListener.Events.publisher(project);
    for (VFileEvent event : events) {
      announce(event, publisher);
    }
  }

  /** Publishes the build-file event a VFS event amounts to, if any. */
  private void announce(VFileEvent event, HaxeBuildEventListener publisher) {
    switch (event) {
      case VFileContentChangeEvent change when concernsBuildFile(change) ->
        publisher.buildFileContentChanged(change.getPath());
      case VFileDeleteEvent deletion when concernsBuildFile(deletion) -> publisher.buildFileDeleted(deletion.getPath());
      case VFileCreateEvent creation when concernsBuildFile(creation) -> publisher.buildFileAdded(creation.getPath());
      case VFileCopyEvent copy when concernsBuildFile(copy) -> publisher.buildFileAdded(copy.getPath());
      case VFileMoveEvent move ->
        announceRelocation(move.getOldPath(), move.getNewPath(), move.getFile(), publisher);
      case VFilePropertyChangeEvent rename when VirtualFile.PROP_NAME.equals(rename.getPropertyName()) ->
        announceRelocation(rename.getOldPath(), rename.getNewPath(), rename.getFile(), publisher);
      default -> { }
    }
  }

  /** A move or rename leaves the old path and arrives at the new one; either side may be a build file. */
  private void announceRelocation(String oldPath,
                                  String newPath,
                                  VirtualFile file,
                                  HaxeBuildEventListener publisher) {
    if (isWatchedPath(oldPath)) publisher.buildFileDeleted(oldPath);
    if (isWatchedPath(newPath) && isInContent(file)) publisher.buildFileAdded(newPath);
  }

  /**
   * Whether a save, creation, copy or deletion concerns a project build file.
   * A move or rename is judged per path instead.
   */
  boolean concernsBuildFile(VFileEvent event) {
    if (!isWatchedPath(event.getPath())) return false;
    return switch (event) {
      // a deleted file is in no content root any more; its path decided above
      case VFileDeleteEvent ignored -> true;
      case VFileContentChangeEvent change -> isInContent(change.getFile());
      case VFileCreateEvent creation -> isInContent(creation.getFile());
      case VFileCopyEvent copy -> isInContent(copy.findCreatedFile());
      default -> false;
    };
  }

  private boolean isInContent(@Nullable VirtualFile file) {
    return file != null && ProjectFileIndex.getInstance(project).isInContent(file);
  }

  private static boolean isWatchedPath(String path) {
    return HaxeBuildFileScanner.hasBuildFileExtension(path) && !path.contains(IDE_SETTINGS_FOLDER);
  }
}
