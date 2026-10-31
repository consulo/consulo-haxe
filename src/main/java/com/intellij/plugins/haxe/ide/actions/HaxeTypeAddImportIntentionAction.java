/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.ide.actions;

import consulo.language.editor.hint.HintManager;
import consulo.language.editor.hint.QuestionAction;
import com.intellij.codeInsight.intention.preview.IntentionPreviewInfo;
import consulo.language.editor.ui.navigation.PsiTargetNavigator;
import consulo.language.editor.intention.HintAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.inject.InjectedLanguageManager;
import consulo.application.ApplicationManager;
import consulo.undoRedo.CommandProcessor;
import consulo.language.editor.WriteCommandAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponent;
import com.intellij.plugins.haxe.util.HaxeAddImportHelper;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.resolve.PsiElementProcessor;
import consulo.language.psi.PsiUtilCore;
import consulo.language.util.IncorrectOperationException;

import java.util.List;
import consulo.localize.LocalizeValue;

/**
 * @author: Fedor.Korotkov
 */
public class HaxeTypeAddImportIntentionAction implements HintAction, QuestionAction, LocalQuickFix {
  private final List<HaxeComponent> candidates;
  private final PsiElement myType;
  private Editor myEditor;

  public HaxeTypeAddImportIntentionAction(PsiElement type, List<HaxeComponent> components) {
    myType = type;
    candidates = components;
  }

  @Override
  public boolean showHint(Editor editor) {
    myEditor = editor;
    TextRange range = InjectedLanguageManager.getInstance(myType.getProject()).injectedToHost(myType, myType.getTextRange());
    HintManager.getInstance().showQuestionHint(editor, getText(), range.getStartOffset(), range.getEndOffset(), this);
    return true;
  }

  @Override
  public LocalizeValue getText() {
    if (candidates.size() > 1) {
      final HaxeClass haxeClass = (HaxeClass)candidates.iterator().next();
      return HaxeBundle.messageValue("add.import.multiple.candidates", haxeClass.getQualifiedName());
    }
    else if (candidates.size() == 1) {
      final HaxeClass haxeClass = (HaxeClass)candidates.iterator().next();
      return LocalizeValue.of(haxeClass.getQualifiedName() + " ?");
    }
    return LocalizeValue.of("");
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of(getText());
  }


  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    invoke(project, myEditor, descriptor.getPsiElement().getContainingFile());
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    return myType.isValid();
  }

  @Override
  public void invoke(final Project project, final Editor editor, PsiFile file) throws IncorrectOperationException {
    if (candidates.size() > 1) {
      PsiElement[] psiElements = candidates.toArray(new PsiElement[0]);
      PsiElementProcessor<PsiElement> processor = element -> {
        CommandProcessor.getInstance().executeCommand(project, () -> doImport(element), getClass().getName(), this);
        return true;
      };
      ApplicationManager.getApplication().invokeLater(() -> {
      new PsiTargetNavigator<>(psiElements)
        .createPopup(project, HaxeBundle.message("choose.class.to.import.title"), processor)
        .showInBestPositionFor(editor);
      });
    }
    else if (!candidates.isEmpty())  {
      doImport(candidates.iterator().next());
    }
  }

  private void doImport(final PsiElement component) {
    PsiFile file = myType.getContainingFile();

    WriteCommandAction.writeCommandAction(myType.getProject(), file)
      .run(() -> {
        // addImport records the import on the fragment (not its text) in the
        // evaluate window; inserts a statement in an ordinary file
        HaxeAddImportHelper.addImport(((HaxeClass)component).getQualifiedName(), file);
        PsiUtilCore.ensureValid(file);
      });
  }

  @Override
  public IntentionPreviewInfo generatePreview(Project project, Editor editor, PsiFile original) {
    PsiFile file = (PsiFile)original.copy();

    HaxeComponent next = candidates.iterator().next();
    if (next instanceof HaxeClass haxeClass) {
      HaxeAddImportHelper.addImport((haxeClass).getQualifiedName(), file);
      return new IntentionPreviewInfo.CustomDiff(HaxeFileType.INSTANCE, null, original.getText(), file.getText(), true);
    }
    return HintAction.super.generatePreview(project, editor, file);
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }

  @Override
  public boolean execute() {
    final PsiFile containingFile = myType.getContainingFile();
    invoke(containingFile.getProject(), myEditor, containingFile);
    return true;
  }
}
