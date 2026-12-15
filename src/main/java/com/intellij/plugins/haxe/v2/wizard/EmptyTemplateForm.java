package com.intellij.plugins.haxe.v2.wizard;

import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

/** Just the module with its src root - the closest thing to Empty Project that is still a Haxe module. */
public final class EmptyTemplateForm extends HaxeTemplateForm {

  @RequiredUIAccess
  @Override
  public void extend(FormBuilder builder) {
  }

  @RequiredUIAccess
  @Override
  public void onStepLeave() {
  }

  @Override
  public @Nullable Output generate(Project project, String projectName) {
    return null;
  }
}
