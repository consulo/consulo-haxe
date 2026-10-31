package com.intellij.plugins.haxe.v2.display;

import consulo.disposer.Disposable;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.util.collection.ContainerUtil;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * A counter that moves whenever a Haxe source changes on disk: saved,
 * created, deleted or moved. Compiler answers come from the files on disk,
 * so an answer taken at an older value describes older sources. Counting
 * starts with the first {@link #getInstance} call.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeSavedSourcesStamp implements Disposable {
  private final AtomicLong stamp = new AtomicLong();

  @Inject
  public HaxeSavedSourcesStamp(Project project) {
    project.getMessageBus().connect(this).subscribe(VirtualFileManager.VFS_CHANGES, new BulkFileListener() {
      @Override
      public void after(List<? extends VFileEvent> events) {
        if (ContainerUtil.exists(events, HaxeSavedSourcesStamp::isHaxeSourceChange)) {
          stamp.incrementAndGet();
        }
      }
    });
  }

  public static HaxeSavedSourcesStamp getInstance(Project project) {
    return project.getService(HaxeSavedSourcesStamp.class);
  }

  public long get() {
    return stamp.get();
  }

  /** Whether the event touches a Haxe source file. */
  public static boolean isHaxeSourceChange(VFileEvent event) {
    VirtualFile file = event.getFile();
    return file != null && HaxeFileType.INSTANCE.getDefaultExtension().equals(file.getExtension());
  }

  @Override
  public void dispose() {
  }
}
