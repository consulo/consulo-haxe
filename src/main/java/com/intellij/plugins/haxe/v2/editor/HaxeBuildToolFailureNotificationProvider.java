package com.intellij.plugins.haxe.v2.editor;

import consulo.annotation.access.RequiredReadAction;
import consulo.fileEditor.EditorNotificationBuilder;
import consulo.fileEditor.FileEditor;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeBuildToolFailures;
import consulo.fileEditor.EditorNotificationProvider;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;
import consulo.annotation.component.ExtensionImpl;
import jakarta.inject.Inject;

/**
 * Banner on an open build file whose last build-tool evaluation failed: the
 * failure the tool window shows on the file's row. {@link HaxeBuildToolFailureBannerRefresh}
 * re-queries it when a failure changes.
 */
@ExtensionImpl
public final class HaxeBuildToolFailureNotificationProvider implements EditorNotificationProvider {

  private final Project project;

  @Inject
  public HaxeBuildToolFailureNotificationProvider(Project project) {
    this.project = project;
  }

  @Override
  public String getId() {
    return "haxe-build-tool-failure";
  }

  @Override
  @RequiredReadAction
  public @Nullable EditorNotificationBuilder buildNotification(VirtualFile file,
                                                               FileEditor fileEditor,
                                                               Supplier<EditorNotificationBuilder> builderFactory) {
    String failure = HaxeBuildToolFailures.getInstance(project).lastFailure(file.getPath());
    if (failure == null) return null;
    return builderFactory.get().asError().withText(LocalizeValue.of(failure));
  }
}
