/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2015 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2019 Eric Bishton
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.model.fixer;

import consulo.language.editor.intention.IntentionAction;
import com.intellij.codeInsight.intention.preview.IntentionPreviewInfo;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.language.psi.PsiFile;
import consulo.language.util.IncorrectOperationException;
import consulo.localize.LocalizeValue;

/**
 * Both an intention (annotator path) and a local quick fix (inspection path):
 * the same fixer instance serves whichever pass reported the problem.
 */
abstract public class HaxeFixer implements IntentionAction, LocalQuickFix, Runnable {
  @FunctionalInterface
  public interface IntentionCallback {
    void run();
  }

  private static class CallbackFixer extends HaxeFixer {
    final private IntentionCallback callback;
    CallbackFixer(String text, IntentionCallback cb) {
      super(text);
      this.callback = cb;
    }
    @Override
    public void run() {
      callback.run();
    }
  }

  private String text;

  public HaxeFixer(String text) {
    this.text = text;
  }

  public static HaxeFixer create(String text, IntentionCallback cb) {
    return new CallbackFixer(text, cb);
  }

  @Override
  public LocalizeValue getText() {
    return LocalizeValue.of(this.text);
  }


  public String getFamilyName() {
    return "semantic";
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    return true;
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    run();
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of(getText());
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    run();
  }

  /**
   * Fixers mutate the real document directly, which the quick-fix preview
   * machinery cannot replay on a file copy; subclasses wanting a preview
   * override the IntentionAction-side generatePreview.
   */
  @Override
  public IntentionPreviewInfo generatePreview(Project project, ProblemDescriptor previewDescriptor) {
    return IntentionPreviewInfo.EMPTY;
  }

  abstract public void run();
}