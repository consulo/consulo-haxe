package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.HaxeReference;
import com.intellij.plugins.haxe.lang.psi.HaxeSwitchCaseCaptureVar;
import com.intellij.plugins.haxe.lang.psi.HaxeSwitchCaseExpr;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluatorContext;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;
import com.intellij.plugins.haxe.lang.psi.HaxeResolveChecks;


@ExtensionImpl
public class HaxeInlayCaptureVariableHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayCaptureVariableHintsProvider() {
    super("haxe.capture.variable", "haxe.capture.variable.hint");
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
      if (element instanceof HaxeSwitchCaseCaptureVar varDeclaration) {
        handleCaptureVarDeclarationHints(element, sink, varDeclaration);
      }
      //TODO mlo:  useful for debugging, not sure if its useful for end user
//      if(element instanceof HaxeSwitchCaseExpr switchCaseExpr) {
//        handleCaptureVarDeclarationHints(element, sink, switchCaseExpr);
//      }
    }


    private static void handleCaptureVarDeclarationHints(PsiElement element,
                                                         DeclarativeInlayTreeSink sink,
                                                         HaxeSwitchCaseCaptureVar varDeclaration) {
      if (varDeclaration.getTypeTag() == null && varDeclaration.getVarInit() == null) {
        ResultHolder result = HaxeExpressionEvaluator.evaluate(varDeclaration, new HaxeExpressionEvaluatorContext(element), null).result;

        addTypeHint(varDeclaration, sink, result);
      }
    }

    private static void handleCaptureVarDeclarationHints(PsiElement element,
                                                         DeclarativeInlayTreeSink sink,
                                                         HaxeSwitchCaseExpr switchCaseExpr) {
      if(switchCaseExpr.getFirstChild() instanceof HaxeReference reference && HaxeResolveChecks.isCaptureVariable(switchCaseExpr)) {
          ResultHolder result = HaxeExpressionEvaluator.evaluate(reference, new HaxeExpressionEvaluatorContext(element), null).result;

          if (!result.isUnknown() && !result.getType().isInvalid()) {
            HaxeTypeHintAnchors.addTypeHint(sink, switchCaseExpr.getTextRange().getEndOffset(), typeTexts(result));
          }
      }
    }
  }
}
