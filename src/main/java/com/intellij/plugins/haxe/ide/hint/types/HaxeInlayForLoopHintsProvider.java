package com.intellij.plugins.haxe.ide.hint.types;


import com.intellij.plugins.haxe.v2.display.HaxeCompilerInlayService;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.inlay.DeclarativeInlayHintsCollector;
import consulo.language.editor.inlay.DeclarativeInlayTreeSink;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.evaluator.HaxeExpressionEvaluator;
import com.intellij.plugins.haxe.model.type.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HaxeInlayForLoopHintsProvider extends HaxeTypeHintsProviderBase {

  public HaxeInlayForLoopHintsProvider() {
    super("haxe.loop.type", "haxe.for.loop.type.hint");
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
      if (element instanceof HaxeForStatement forStatement) {
        handleForEachHints(element, sink, forStatement);
      }
    }


    private static void handleForEachHints(PsiElement element, DeclarativeInlayTreeSink sink, HaxeForStatement forStatement) {
      HaxeIterable iterable = forStatement.getIterable();
      HaxeKeyValueIterator keyValueIterator = forStatement.getKeyValueIterator();
      HaxeGenericResolver resolver = HaxeGenericResolverUtil.generateResolverFromScopeParents(forStatement);
      if (iterable != null && keyValueIterator == null) {
        HaxeValueIterator valueIterator = forStatement.getValueIterator();
        if (valueIterator != null) {
          ResultHolder type = HaxeTypeResolver.getPsiElementType(valueIterator, element, resolver);
          addTypeHint(valueIterator, sink, type);
        }
      }
      if (keyValueIterator != null) {
        HaxeIteratorkey iteratorKey = keyValueIterator.getIteratorkey();
        HaxeIteratorValue iteratorValue = keyValueIterator.getIteratorValue();

        ResultHolder keyType = HaxeExpressionEvaluator.findIteratorType(iteratorKey);
        ResultHolder valueType = HaxeExpressionEvaluator.findIteratorType(iteratorValue);

        addTypeHint(iteratorKey, sink, keyType);
        addTypeHint(iteratorValue, sink, valueType);
      }
    }
  }
}
