package com.intellij.plugins.haxe.util.ui;

import consulo.ui.UIAccess;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.project.Project;
import consulo.ui.ex.awt.TextFieldWithBrowseButton;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import org.jspecify.annotations.Nullable;
import consulo.fileChooser.FileChooser;

/**
 * Shared browse-button wiring for path fields (run-configuration editors,
 * tool-window dialogs): one place for the chooser behavior, so a UX tweak
 * reaches every field (before extraction, the "open at the current path"
 * improvement had reached only two of the three copies).
 */
public final class HaxePathFieldChoosers {
  private HaxePathFieldChoosers() {
  }

  /**
   * Wires the field's browse button: a file chooser (opening at the field's
   * current path) whose choice replaces the field text, with
   * system-dependent separators. Also caps the field's PREFERRED width — a
   * long path must not size the whole dialog (the form still stretches the
   * field to the dialog's actual width).
   */
  public static void browseInto(Project project, TextFieldWithBrowseButton field, FileChooserDescriptor descriptor) {
    field.getTextField().setColumns(25);

    field.addActionListener(e -> {
      UIAccess uiAccess = UIAccess.current();
      FileChooser.chooseFile(descriptor, project, currentSelection(field)).whenCompleteAsync((file, error) -> {
        if (file != null) {
          field.setText(FileUtil.toSystemDependentName(file.getPath()));
        }
      }, uiAccess);
    });
  }

  // The chooser opens at the field's current path (or its nearest existing
  // ancestor) instead of the default location. Null (empty/unresolvable text,
  // e.g. a module-relative path) falls back to the chooser's own default.
  private static @Nullable VirtualFile currentSelection(TextFieldWithBrowseButton field) {
    String text = field.getText().trim();
    if (text.isEmpty()) {
      return null;
    }
    try {
      Path path = Path.of(text);
      if (!path.isAbsolute()) {
        return null;
      }
      while (path != null && !Files.exists(path)) {
        path = path.getParent();
      }
      return path != null ? LocalFileSystem.getInstance().findFileByNioFile(path) : null;
    } catch (InvalidPathException e) {
      return null;
    }
  }
}
