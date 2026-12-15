package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.HaxeEnumExtractedValueReference;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HaxeInlayEnumExtractorHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayEnumExtractorHintsProvider() {
    super("haxe.enum.extractor", "haxe.enum.extractor.hint");
  }

  @Nullable
  @Override
  public DeclarativeInlayHintsCollector createCollector(PsiFile file, Editor editor) {
    if (HaxeCompilerInlayService.isActive(file.getProject())) return null;
    return new TypeCollector();
  }

  private static class TypeCollector extends HaxeSharedBypassCollector {

    @Override
    public void collectFromElement(PsiElement element, DeclarativeInlayTreeSink sink) {
      if (element instanceof HaxeEnumExtractedValueReference extractedValue) {
        handleEnumArgumentExtractorHints(sink, extractedValue);
      }
    }

    private static void handleEnumArgumentExtractorHints(DeclarativeInlayTreeSink sink, HaxeEnumExtractedValueReference extractedValue) {
      ResultHolder type = HaxeExpressionEvaluator.evaluate(extractedValue, null).result;
      addTypeHint(extractedValue, sink, type);
    }
  }
}
