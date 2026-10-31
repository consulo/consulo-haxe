package com.intellij.plugins.haxe.v2.display;

import consulo.fileEditor.FileEditor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.ide.impl.idea.ui.EditorNotificationPanel;
import consulo.fileEditor.EditorNotificationProvider;
import org.jspecify.annotations.Nullable;

import javax.swing.JComponent;
import java.util.function.Function;
import consulo.annotation.component.ExtensionImpl;

/**
 * Banner on a generated-code preview whose dump is older than the Haxe
 * sources on disk, with a link that builds a fresh dump and opens it in the
 * preview's place. {@link HaxeGeneratedPreviewStaleRefresh} re-queries it
 * when a source changes.
 */
@ExtensionImpl
public final class HaxeGeneratedPreviewStaleNotificationProvider implements EditorNotificationProvider {

  @Override
  @Nullable
  public Function<? super FileEditor, ? extends JComponent> collectNotificationData(Project project,
                                                                                   VirtualFile file) {
    if (!HaxeGeneratedCodePreview.isStale(project, file)) return null;
    return fileEditor -> stalePanel(project, file, fileEditor);
  }

  private static EditorNotificationPanel stalePanel(Project project,
                                                    VirtualFile file,
                                                    FileEditor fileEditor) {
    EditorNotificationPanel panel = new EditorNotificationPanel(fileEditor, EditorNotificationPanel.Status.Warning)
      .text(HaxeBundle.message("haxe.generated.preview.stale"));
    String regenerate = HaxeBundle.message("haxe.generated.preview.regenerate");
    panel.createActionLabel(regenerate, () -> HaxeGeneratedPreviewTarget.regenerate(project, file, fileEditor));
    return panel;
  }
}
