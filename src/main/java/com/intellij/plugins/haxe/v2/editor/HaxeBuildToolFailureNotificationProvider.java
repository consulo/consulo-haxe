package com.intellij.plugins.haxe.v2.editor;

import consulo.fileEditor.FileEditor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeBuildToolFailures;
import consulo.ide.impl.idea.ui.EditorNotificationPanel;
import consulo.fileEditor.EditorNotificationProvider;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.util.function.Function;
import consulo.annotation.component.ExtensionImpl;

/**
 * Banner on an open build file whose last build-tool evaluation failed: the
 * failure the tool window shows on the file's row. {@link HaxeBuildToolFailureBannerRefresh}
 * re-queries it when a failure changes.
 */
@ExtensionImpl
public final class HaxeBuildToolFailureNotificationProvider implements EditorNotificationProvider {

  @Override
  @Nullable
  public Function<? super FileEditor, ? extends JComponent> collectNotificationData(Project project,
                                                                                   VirtualFile file) {
    String failure = HaxeBuildToolFailures.getInstance(project).lastFailure(file.getPath());
    if (failure == null) return null;
    return fileEditor -> new EditorNotificationPanel(fileEditor, EditorNotificationPanel.Status.Error).text(failure);
  }
}
