package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.DefaultHighlightingSettingProvider;
import consulo.language.editor.FileHighlightingSetting;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ExtensionImpl;

/**
 * Runs generated-code previews at the "Syntax" highlighting level. Annotators
 * still run: the color annotators paint the preview, and the semantic ones
 * skip preview files themselves (see {@code AnnotatorUtil.isInGeneratedPreview}).
 * Inspections and external annotators are skipped entirely, because on a
 * reconstruction they could only report noise.
 */
@ExtensionImpl
public class HaxeGeneratedPreviewHighlightingSetting extends DefaultHighlightingSettingProvider {

  @Override
  @Nullable
  public FileHighlightingSetting getDefaultSetting(Project project, VirtualFile file) {
    return HaxeGeneratedCodePreview.isPreview(file) ? FileHighlightingSetting.SKIP_INSPECTION : null;
  }
}
