package com.intellij.plugins.haxe.ide.hint.types;

import com.intellij.codeInsight.hints.declarative.*;
import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.lang.psi.HaxeLocalFunctionDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeMethodDeclaration;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

public class HaxeInlayReturnTypeHintsProvider implements InlayHintsProvider {

  @Nullable
  @Override
  public InlayHintsCollector createCollector(PsiFile file, Editor editor) {
    if (HaxeCompilerInlayService.isActive(file.getProject())) return null;
    return new TypeCollector();
  }

  private static class TypeCollector extends HaxeSharedBypassCollector {

    @Override
    public void collectFromElement(PsiElement element, InlayTreeSink sink) {
      if (element instanceof HaxeMethodDeclaration fieldDeclaration) {
        handleMethodDeclarationHints(sink, fieldDeclaration);
      }else if (element instanceof HaxeLocalFunctionDeclaration functionDeclaration) {
        handleFunctionDeclarationHints(sink, functionDeclaration);
      }
    }

    private void handleFunctionDeclarationHints(InlayTreeSink sink, HaxeLocalFunctionDeclaration declaration) {

      if (declaration.getTypeTag() == null) {
        SpecificFunctionReference functionReference = HaxeTypeResolver.getPsiElementType(declaration, null).getFunctionType();
        if (functionReference != null) {
          addTypeHint(declaration, sink, functionReference.getReturnType());
        }
      }
    }

    private void handleMethodDeclarationHints(InlayTreeSink sink, HaxeMethodDeclaration declaration) {
      HaxeMethodModel methodModel = declaration.getModel();

      if (methodModel != null && methodModel.getReturnTypeTagPsi() == null && !methodModel.isConstructor()) {
        HaxeGenericResolver resolver = methodModel.getGenericResolver(null);
        resolver = resolver.withTypeParametersAsType(methodModel.getGenericParams());
        addTypeHint(declaration, sink, methodModel.getReturnType(resolver));
      }
    }
  }
}
