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
import java.util.Map;

public class KeyValueIteratorForLoopIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "haxe.KeyValueIteratorForLoopIntention";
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
    return HaxeLocalize.intentionKeyValueIteratorForLoopDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionKeyValueIteratorForLoopBefore(),
      HaxeLocalize.intentionKeyValueIteratorForLoopAfter()
    ));
  }

  public KeyValueIteratorForLoopIntention() {
  }


  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.create.loop.key.value");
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
      HaxeForStatement forLoop = HaxeElementGenerator.createForInLoop(project, "key", "value", reference.getText());
      forLoop = (HaxeForStatement)reference.replace(forLoop.copy());

      if (!editor.isViewer()) {
        CodeInsightUtilCore.forcePsiPostprocessAndRestoreElement(forLoop);
        HaxeKeyValueIterator keyValueIterator = forLoop.getKeyValueIterator();

        introduceKeyValueIterators(editor, keyValueIterator);
      }
    }
  }




  private static void introduceKeyValueIterators(Editor editor, HaxeKeyValueIterator keyValueIterator) {
    HaxeIteratorkey keyItr = keyValueIterator.getIteratorkey();
    HaxeIteratorValue valueItr = keyValueIterator.getIteratorValue();

    HaxeComponentName keyNamed = keyItr.getComponentName();
    HaxeComponentName valueNamed = valueItr.getComponentName();

    final var introducer = new HaxeIntroduceHandler.HaxeInplaceVariableIntroducer(keyNamed, editor, List.of(), Map.of( valueNamed, "value"),
                                                                                  "Introduce key-value iterator");
    introducer.setElementToRename(keyNamed);
    TextRange range = keyNamed.getTextRange();
    editor.getSelectionModel().setSelection(range.getStartOffset(), range.getEndOffset());
    editor.getCaretModel().moveToOffset(range.getEndOffset());
    introducer.performInplaceRefactoring(new LinkedHashSet<>(List.of()));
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
    return HaxeIterationProtocol.iterates(value, true, reference);
  }
}