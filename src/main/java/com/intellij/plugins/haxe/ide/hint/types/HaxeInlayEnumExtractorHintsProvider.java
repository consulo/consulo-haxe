package com.intellij.plugins.haxe.ide.hint.types;

import com.intellij.codeInsight.hints.declarative.*;
import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.lang.psi.HaxeEnumExtractedValueReference;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

public class HaxeInlayEnumExtractorHintsProvider implements InlayHintsProvider {

  @Nullable
  @Override
  public InlayHintsCollector createCollector(PsiFile file, Editor editor) {
    if (HaxeCompilerInlayService.isActive(file.getProject())) return null;
    return new TypeCollector();
  }

  private static class TypeCollector extends HaxeSharedBypassCollector {

    @Override
    public void collectFromElement(PsiElement element, InlayTreeSink sink) {
      if (element instanceof HaxeEnumExtractedValueReference extractedValue) {
        handleEnumArgumentExtractorHints(sink, extractedValue);
      }
    }

    private static void handleEnumArgumentExtractorHints(InlayTreeSink sink, HaxeEnumExtractedValueReference extractedValue) {
      ResultHolder type = HaxeExpressionEvaluator.evaluate(extractedValue, null).result;
      addTypeHint(extractedValue, sink, type);
    }
  }
}
