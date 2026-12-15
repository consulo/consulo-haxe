package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalFunctionDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeMethodDeclaration;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HaxeInlayReturnTypeHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayReturnTypeHintsProvider() {
    super("haxe.return.type", "haxe.return.type.hint");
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
      if (element instanceof HaxeMethodDeclaration fieldDeclaration) {
        handleMethodDeclarationHints(sink, fieldDeclaration);
      }else if (element instanceof HaxeLocalFunctionDeclaration functionDeclaration) {
        handleFunctionDeclarationHints(sink, functionDeclaration);
      }
    }

    private void handleFunctionDeclarationHints(DeclarativeInlayTreeSink sink, HaxeLocalFunctionDeclaration declaration) {

      if (declaration.getTypeTag() == null) {
        SpecificFunctionReference functionReference = HaxeTypeResolver.getPsiElementType(declaration, null).getFunctionType();
        if (functionReference != null) {
          addTypeHint(declaration, sink, functionReference.getReturnType());
        }
      }
    }

    private void handleMethodDeclarationHints(DeclarativeInlayTreeSink sink, HaxeMethodDeclaration declaration) {
      HaxeMethodModel methodModel = declaration.getModel();

      if (methodModel != null && methodModel.getReturnTypeTagPsi() == null && !methodModel.isConstructor()) {
        HaxeGenericResolver resolver = methodModel.getGenericResolver(null);
        resolver = resolver.withTypeParametersAsType(methodModel.getGenericParams());
        addTypeHint(declaration, sink, methodModel.getReturnType(resolver));
      }
    }
  }
}
