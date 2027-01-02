package com.intellij.plugins.haxe.ide.actions;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.model.HaxeMemberModel;
import com.intellij.plugins.haxe.model.HaxeModel;
import com.intellij.plugins.haxe.model.HaxeModelTarget;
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


public class HaxeStaticMemberAddImportIntentionAction implements HintAction, QuestionAction, LocalQuickFix {
  private final List<HaxeMemberModel> candidates;
  private final PsiElement myReference;
  private Editor myEditor;

  public HaxeStaticMemberAddImportIntentionAction(PsiElement reference, List<HaxeMemberModel> members) {
    myReference = reference;
    candidates = members;
  }

  @Override
  public boolean showHint(Editor editor) {
    myEditor = editor;
    TextRange range = InjectedLanguageManager.getInstance(myReference.getProject()).injectedToHost(myReference, myReference.getTextRange());
    HintManager.getInstance().showQuestionHint(editor, getName(), range.getStartOffset(), range.getEndOffset(), this);
    return true;
  }

  @Override
  public LocalizeValue getName() {
    if (candidates.size() > 1) {
      final HaxeMemberModel model = candidates.getFirst();
      return HaxeBundle.messageValue("add.import.multiple.candidates", model.getQualifiedInfo().toShortendImportReferenceString());
    }
    else if (candidates.size() == 1) {
      final HaxeMemberModel model = candidates.getFirst();
      return LocalizeValue.of(model.getQualifiedInfo().toShortendImportReferenceString() + " ?");
    }
    return LocalizeValue.of("");
  }


  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    return myReference.isValid();
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    Editor editor = descriptor.getEditor() != null ? descriptor.getEditor() : myEditor;
    if (candidates.size() > 1) {
      PsiElement[] psiElements = candidates.stream().map(haxeMemberModel -> haxeMemberModel.getNamedComponentPsi()).toArray(PsiElement[]::new);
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
      doImport(candidates.getFirst().getMemberPsi());
    }
  }

  private void doImport(final PsiElement component) {
    PsiFile file = myReference.getContainingFile();

    WriteCommandAction.writeCommandAction(file)
      .run(() -> {
        if(component instanceof HaxeModelTarget target) {
          HaxeModel model = target.getModel();
          String qname = model.getQualifiedInfo().toShortendImportReferenceString();
          // addImport holds the import on the fragment in the evaluate window;
          // inserts a statement in an ordinary file
          HaxeAddImportHelper.addImport(qname, file);
          PsiUtilCore.ensureValid(file);
        }
      });
  }


  @Override
  public boolean startInWriteAction() {
    return true;
  }

  @Override
  public boolean execute() {
    final PsiFile containingFile = myReference.getContainingFile();
    Project project = containingFile.getProject();
    applyFix(project, IntentionContext.of(project, myEditor, containingFile).createDescriptor(this));
    return true;
  }
}
