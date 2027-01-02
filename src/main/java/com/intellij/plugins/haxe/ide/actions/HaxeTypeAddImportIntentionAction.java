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

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponent;
import com.intellij.plugins.haxe.util.HaxeAddImportHelper;
import consulo.application.Application;
import consulo.application.ApplicationManager;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.hint.HintManager;
import consulo.language.editor.hint.QuestionAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.intention.HintAction;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.editor.ui.navigation.PsiTargetNavigationService;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.resolve.PsiElementProcessor;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;

import java.util.List;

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
    HintManager.getInstance().showQuestionHint(editor, getName(), range.getStartOffset(), range.getEndOffset(), this);
    return true;
  }

  @Override
  public LocalizeValue getName() {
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
  public boolean isAvailable(ProblemDescriptor descriptor) {
    return myType.isValid();
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    Editor editor = descriptor.getEditor() != null ? descriptor.getEditor() : myEditor;
    if (candidates.size() > 1) {
      PsiElement[] psiElements = candidates.toArray(new PsiElement[0]);
      PsiElementProcessor<PsiElement> processor = element -> {
        CommandProcessor.getInstance().executeCommand(project, () -> doImport(element), getClass().getName(), this);
        return true;
      };
      ApplicationManager.getApplication().invokeLater(() -> {
      Application.get().getInstance(PsiTargetNavigationService.class)
        .<PsiElement>newNavigator(() -> List.of(psiElements))
        .title(LocalizeValue.of(HaxeBundle.message("choose.class.to.import.title")))
        .processor(processor)
        .createPopup(project, editor::showPopupInBestPositionFor);
      });
    }
    else if (!candidates.isEmpty())  {
      doImport(candidates.iterator().next());
    }
  }

  private void doImport(final PsiElement component) {
    PsiFile file = myType.getContainingFile();

    WriteCommandAction.writeCommandAction(file)
      .run(() -> {
        // addImport records the import on the fragment (not its text) in the
        // evaluate window; inserts a statement in an ordinary file
        HaxeAddImportHelper.addImport(((HaxeClass)component).getQualifiedName(), file);
        PsiUtilCore.ensureValid(file);
      });
  }


  @Override
  public boolean startInWriteAction() {
    return true;
  }

  @Override
  public boolean execute() {
    final PsiFile containingFile = myType.getContainingFile();
    Project project = containingFile.getProject();
    applyFix(project, IntentionContext.of(project, myEditor, containingFile).createDescriptor(this));
    return true;
  }
}
