package com.intellij.plugins.haxe.v2.wizard;

import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * One template's fields and generation. The wizard step adds the fields to
 * its form ({@link #extend}) and snapshots them when left ({@link #onStepLeave});
 * generation then works off the snapshot, outside the UI thread's
 * component access.
 */
public abstract class HaxeTemplateForm {

  /**
   * What a template generates: files by path relative to the content root,
   * and the one of them that becomes the active build file (with the
   * selected target for lime-family projects).
   */
  public record Output(Map<String, String> files, @Nullable String buildFileName, @Nullable String targetId) {
  }

  @RequiredUIAccess
  public abstract void extend(FormBuilder builder);

  @RequiredUIAccess
  public abstract void onStepLeave();

  /**
   * @param projectName the module name the wizard creates - the default of the fields following it
   * @return null when the template writes nothing beyond the module itself
   */
  public abstract @Nullable Output generate(Project project, String projectName);

  /** Empty or blank text falls back to {@code defaultValue}. */
  protected static String orDefault(@Nullable String text, String defaultValue) {
    return text == null || text.isBlank() ? defaultValue : text.trim();
  }

  protected static int orDefault(@Nullable Integer value, int defaultValue) {
    return value == null || value <= 0 ? defaultValue : value;
  }
}
