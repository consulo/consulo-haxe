package com.intellij.plugins.haxe.ide.annotator.semantics;

import com.intellij.codeInsight.intention.CommonIntentionAction;
import com.intellij.codeInsight.intention.preview.IntentionPreviewInfo;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.codeEditor.Editor;
import consulo.application.dumb.DumbAware;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeAdditiveExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import com.intellij.plugins.haxe.model.HaxeDocumentModel;
import com.intellij.plugins.haxe.model.fixer.HaxeFixer;
import com.intellij.plugins.haxe.model.fixer.HaxeStringEscapeUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.List;

import static com.intellij.plugins.haxe.ide.annotator.semantics.HaxeStringInterpolationUtil.convertToInterpolationFix;
import static com.intellij.plugins.haxe.ide.annotator.semantics.HaxeStringInterpolationUtil.stripStringWrapping;
import static com.intellij.plugins.haxe.ide.annotator.semantics.HaxeStringTemplateUtils.*;


public class HaxeStringAnnotator implements Annotator, DumbAware {



  // the interpolation-quote check lives in HaxeStringInterpolationQuoteInspection;
  // this annotator keeps only the INFORMATION-level convert/merge suggestions
  @Override
  public void annotate(PsiElement element, AnnotationHolder holder) {
    if (AnnotatorUtil.shouldSkip(element)) return;

    if(element instanceof HaxeAdditiveExpression additiveExpression) {
        checkInterpolation(additiveExpression, holder);
    }
  }


  private void checkInterpolation(HaxeAdditiveExpression additiveExpression, AnnotationHolder holder) {
    List<HaxeExpression> expressionList = additiveExpression.getExpressionList();
    boolean containsString = expressionList.stream().anyMatch(HaxeStringLiteralExpression.class::isInstance);
    boolean allStrings = expressionList.stream().allMatch(HaxeStringInterpolationUtil::allElementsAreString);


    if(containsString && !allStrings) {
      // suggest interpolation
      holder.newAnnotation(HighlightSeverity.INFORMATION, HaxeBundle.message("haxe.semantic.convert.to.string.interpolation"))
              .range(additiveExpression)
              .withFix(convertToInterpolationFix(additiveExpression))
              .create();

    }else if(allStrings) {
      holder.newAnnotation(HighlightSeverity.INFORMATION, HaxeBundle.message("haxe.semantic.merge.concatenated.strings"))
              .range(additiveExpression)
              .withFix(mergeStringsFix(additiveExpression))
              .create();
    }
  }

  private CommonIntentionAction mergeStringsFix(HaxeAdditiveExpression additiveExpression) {
    return new HaxeFixer(HaxeBundle.message("haxe.semantic.merge.concatenated.strings")) {

      @Override
      public IntentionPreviewInfo generatePreview(Project project, Editor editor, PsiFile file) {
        HaxeAdditiveExpression elementInCopy = PsiTreeUtil.findSameElementInCopy(additiveExpression, file);
        HaxeDocumentModel documentModel = new HaxeDocumentModel(editor.getDocument(), file);
        if(elementInCopy != null) {
          execute(elementInCopy, documentModel);
          return IntentionPreviewInfo.DIFF;
        }
        return IntentionPreviewInfo.EMPTY;
      }

      @Override
      public void run() {
        HaxeDocumentModel documentModel = HaxeDocumentModel.fromElement(additiveExpression);
        execute(additiveExpression, documentModel);
      }

      private void execute(HaxeAdditiveExpression additiveExpression, HaxeDocumentModel documentModel) {

        HaxeAdditiveExpression topMostAdditiveExpression = additiveExpression;
        while(topMostAdditiveExpression.getParent() instanceof HaxeAdditiveExpression parentAdditiveExpression) {
          if(parentAdditiveExpression.getExpressionList().stream().allMatch(HaxeStringInterpolationUtil::resultIsString)) {
            topMostAdditiveExpression = parentAdditiveExpression;
          }else {
            break;
          }
        }
        boolean onlyDoubleQuotes = onlyDoubleQuoteStrings(topMostAdditiveExpression);
        String merged = performMerge(topMostAdditiveExpression, onlyDoubleQuotes);

        if(onlyDoubleQuotes) {
          documentModel.replaceElementText(topMostAdditiveExpression, DOUBLE_QUOTE + merged+ DOUBLE_QUOTE);
        }else {
          documentModel.replaceElementText(topMostAdditiveExpression, SINGE_QUOTE + merged+ SINGE_QUOTE);
        }
      }
    };
  }



  private String performMerge(HaxeAdditiveExpression additiveExpression, boolean onlyDoubleQuotes) {
    List<HaxeExpression> expressionList = additiveExpression.getExpressionList();
    HaxeExpression left = expressionList.getFirst();
    HaxeExpression right = expressionList.getLast();
    return performMerge(left, right, onlyDoubleQuotes);
  }

  private String performMerge(HaxeExpression left, HaxeExpression right, boolean onlyDoubleQuotes) {

    String leftText = getStringValue(left, onlyDoubleQuotes);
    String rightText = getStringValue(right, onlyDoubleQuotes);

    if(!onlyDoubleQuotes) {
      if (left instanceof HaxeStringLiteralExpression && left.getText().startsWith(DOUBLE_QUOTE)) {
        leftText = HaxeStringEscapeUtil.TO_SINGLE_QUOTE_TRANSLATOR.translate(leftText);
      }
      if (right instanceof HaxeStringLiteralExpression && right.getText().startsWith(DOUBLE_QUOTE)) {
        rightText = HaxeStringEscapeUtil.TO_SINGLE_QUOTE_TRANSLATOR.translate(rightText);
      }
    }

    return leftText + rightText;
  }

  private String getStringValue(HaxeExpression element, boolean onlyDoubleQuotes) {
    if(element instanceof HaxeAdditiveExpression additiveExpression) {
     return performMerge(additiveExpression, onlyDoubleQuotes);
    }else if (element instanceof HaxeStringLiteralExpression){
      return stripStringWrapping(element.getText());
    }else {
      return element.getText();
    }
  }


  private static boolean onlyDoubleQuoteStrings(HaxeExpression element) {
    if (element instanceof HaxeStringLiteralExpression literalExpression) {
      return literalExpression.getText().startsWith(DOUBLE_QUOTE);
    }
    if(element instanceof HaxeAdditiveExpression additiveExpression) {
      List<HaxeExpression> expressionList = additiveExpression.getExpressionList();
      HaxeExpression left = expressionList.getFirst();
      HaxeExpression right = expressionList.getLast();
      return onlyDoubleQuoteStrings(left) || onlyDoubleQuoteStrings(right);
    }
    return false;
  }


}
