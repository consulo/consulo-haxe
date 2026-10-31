package com.intellij.plugins.haxe.ide.actions;

import consulo.language.editor.hint.HintManager;
import consulo.language.editor.hint.QuestionAction;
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
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import com.intellij.plugins.haxe.model.HaxeMemberModel;
import com.intellij.plugins.haxe.model.HaxeModel;
import com.intellij.plugins.haxe.model.HaxeModelTarget;
import com.intellij.plugins.haxe.util.HaxeAddImportHelper;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.resolve.PsiElementProcessor;
import consulo.language.psi.PsiUtilCore;
import consulo.language.util.IncorrectOperationException;

import java.util.List;
import consulo.localize.LocalizeValue;
import consulo.application.Application;
import consulo.language.editor.ui.navigation.PsiTargetNavigationService;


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
    HintManager.getInstance().showQuestionHint(editor, getText(), range.getStartOffset(), range.getEndOffset(), this);
    return true;
  }

  @Override
  public LocalizeValue getText() {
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
  public LocalizeValue getName() {
    return getText();
  }


  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    invoke(project, myEditor, descriptor.getPsiElement().getContainingFile());
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    return myReference.isValid();
  }

  @Override
  public void invoke(final Project project, final Editor editor, PsiFile file) throws IncorrectOperationException {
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
        .createPopup(project, popup -> popup.showInBestPositionFor(editor));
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
    invoke(containingFile.getProject(), myEditor, containingFile);
    return true;
  }
}
