package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;


@ExtensionImpl
public class HaxeInlayLocalVariableHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayLocalVariableHintsProvider() {
    super("haxe.local.variable", "haxe.local.variable.hint");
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
      if (element instanceof HaxeLocalVarDeclaration varDeclaration) {
        handleLocalVarDeclarationHints(sink, varDeclaration);
      }
    }


    private static void handleLocalVarDeclarationHints(DeclarativeInlayTreeSink sink, HaxeLocalVarDeclaration varDeclaration) {
      if (varDeclaration instanceof  HaxeSwitchCaseCaptureVar) return; // handled by HaxeInlayCaptureVariableHintsProvider
      HaxeTypeTag tag = varDeclaration.getTypeTag();
      if (tag == null) {
        // attempts to resolve type from init or usage
        ResultHolder type = HaxeTypeResolver.getPsiElementType(varDeclaration, null);

        addTypeHint(varDeclaration, sink, type);
      }
    }
  }
}
