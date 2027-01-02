package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.ide.refactoring.introduceVariable.HaxeIntroduceHandler;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.evaluator.HaxeIterationProtocol;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import com.intellij.plugins.haxe.util.UsefulPsiTreeUtil;
import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.editor.CodeInsightUtilCore;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.editor.intention.IntentionExample;
import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;

public class IteratorForLoopIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.IteratorForLoopIntention";
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue[] getGroupPath() {
    return new LocalizeValue[0];
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeLocalize.intentionIteratorForLoopDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionIteratorForLoopBefore(),
      HaxeLocalize.intentionIteratorForLoopAfter()
    ));
  }

  public IteratorForLoopIntention() {
  }


  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.create.loop");
  }

  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    Editor editor = context.editor();
    PsiFile file = context.file();
    if (file.getLanguage() != HaxeLanguage.INSTANCE) return null;
    HaxeReference reference = attemptToFindIterableExpression(editor, file);
    return hasIterator(reference) ? getName() : null;
  }


  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    Editor editor = context.editor();
    PsiFile file = context.file();
    HaxeReference reference = attemptToFindIterableExpression(editor, file);
    if (reference != null) {
      HaxeForStatement itr = HaxeElementGenerator.createForInLoop(project, "itr", reference.getText());
      itr = (HaxeForStatement)reference.replace(itr.copy());

      if (!editor.isViewer()) {
        CodeInsightUtilCore.forcePsiPostprocessAndRestoreElement(itr);
        HaxeValueIterator valueIterator = itr.getValueIterator();
        if (valueIterator != null ) {
          HaxeComponentName name = valueIterator.getComponentName();
          final var introducer = new HaxeIntroduceHandler.HaxeInplaceVariableIntroducer(name, editor, List.of(), "Introduce loop iterator");
          introducer.setElementToRename(name);
          TextRange range = name.getTextRange();
          editor.getSelectionModel().setSelection(range.getStartOffset(), range.getEndOffset());
          editor.getCaretModel().moveToOffset(range.getEndOffset());
          introducer.performInplaceRefactoring(new LinkedHashSet<>(List.of()));
        }
      }
    }
  }


  private HaxeReference attemptToFindIterableExpression(Editor editor, PsiFile file) {
    PsiElement psiElement = file.findElementAt(editor.getCaretModel().getOffset());
    if (psiElement instanceof PsiWhiteSpace) {
      psiElement = UsefulPsiTreeUtil.getPrevSiblingSkippingCondition(psiElement, element -> !(element instanceof HaxePsiCompositeElement), true);
    }
    if (psiElement == null) return null;

     return psiElement instanceof HaxeReference reference ? reference : PsiTreeUtil.getParentOfType(psiElement, HaxeReference.class);
  }

  private static boolean hasIterator(@Nullable HaxeReference reference) {
    if (reference == null) return false;
    ResultHolder value = HaxeExpressionEvaluator.evaluate(reference, null).result;
    return HaxeIterationProtocol.iterates(value, false, reference);
  }

}