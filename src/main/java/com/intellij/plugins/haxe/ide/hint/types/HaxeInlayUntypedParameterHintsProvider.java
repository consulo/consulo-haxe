package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.HaxeParameter;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluatorContext;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;


@ExtensionImpl
public class HaxeInlayUntypedParameterHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayUntypedParameterHintsProvider() {
    super("haxe.untyped.parameter.type", "haxe.untyped.parameter.hint");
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
      //Handles both function-literal and method parameters.
      // methods infer untyped parameters from their usage in the body first, then from
      // call sites (see HaxeUntypedParameterInference)
      if (element instanceof HaxeParameter parameter) {
        if (parameter.getTypeTag() == null && parameter.getVarInit() == null) {
          handleUntypedParameterHints(parameter, sink);
        }
      }
    }


    private static void handleUntypedParameterHints(HaxeParameter parameter, DeclarativeInlayTreeSink sink) {
      ResultHolder result = HaxeExpressionEvaluator.evaluate(parameter, new HaxeExpressionEvaluatorContext(parameter), null).result;
      addTypeHint(parameter, sink, result);
    }
  }
}
