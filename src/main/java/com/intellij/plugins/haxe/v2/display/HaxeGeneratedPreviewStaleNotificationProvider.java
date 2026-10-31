package com.intellij.plugins.haxe.v2.display;

import consulo.annotation.access.RequiredReadAction;
import consulo.fileEditor.EditorNotificationBuilder;
import consulo.fileEditor.FileEditor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.fileEditor.EditorNotificationProvider;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;
import consulo.annotation.component.ExtensionImpl;
import jakarta.inject.Inject;

/**
 * Banner on a generated-code preview whose dump is older than the Haxe
 * sources on disk, with a link that builds a fresh dump and opens it in the
 * preview's place. {@link HaxeGeneratedPreviewStaleRefresh} re-queries it
 * when a source changes.
 */
@ExtensionImpl
public final class HaxeGeneratedPreviewStaleNotificationProvider implements EditorNotificationProvider {

  private final Project project;

  @Inject
  public HaxeGeneratedPreviewStaleNotificationProvider(Project project) {
    this.project = project;
  }

  @Override
  public String getId() {
    return "haxe-generated-preview-stale";
  }

  @Override
  @RequiredReadAction
  public @Nullable EditorNotificationBuilder buildNotification(VirtualFile file,
                                                               FileEditor fileEditor,
                                                               Supplier<EditorNotificationBuilder> builderFactory) {
    if (!HaxeGeneratedCodePreview.isStale(project, file)) return null;
    return builderFactory.get()
      .asWarning()
      .withText(HaxeBundle.messageValue("haxe.generated.preview.stale"))
      .withAction(HaxeBundle.messageValue("haxe.generated.preview.regenerate"),
                  event -> HaxeGeneratedPreviewTarget.regenerate(project, file, fileEditor));
  }
}
