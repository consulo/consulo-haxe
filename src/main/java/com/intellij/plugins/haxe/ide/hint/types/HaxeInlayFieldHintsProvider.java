package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.HaxeExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import com.intellij.plugins.haxe.model.HaxeFieldModel;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolver;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolverUtil;
import com.intellij.plugins.haxe.model.type.HaxeTypeResolver;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HaxeInlayFieldHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayFieldHintsProvider() {
    super("haxe.field.type", "haxe.field.hint");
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
      if (element instanceof HaxeFieldDeclaration fieldDeclaration) {
        handleFieldDeclarationHints(element, sink, fieldDeclaration);
      }
    }


    private static void handleFieldDeclarationHints(PsiElement element,
                                                    DeclarativeInlayTreeSink sink,
                                                    HaxeFieldDeclaration fieldDeclaration) {
      HaxeFieldModel field = (HaxeFieldModel)fieldDeclaration.getModel();

      if (!field.hasTypeTag()) {

        HaxeExpression expression = field.getInitializerExpression();
        if (expression != null) {

          HaxeGenericResolver resolver = HaxeGenericResolverUtil.generateResolverFromScopeParents(expression);
          ResultHolder type = HaxeTypeResolver.getPsiElementType(element,  resolver);

          addTypeHint(fieldDeclaration, sink, type);
        }
      }
    }
  }
}
