package com.intellij.plugins.haxe.ide;

import consulo.language.editor.navigation.GotoDeclarationHandler;
import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerGotoDeclarationHandler;
import consulo.language.psi.PsiElement;
import org.jspecify.annotations.Nullable;
import consulo.language.editor.navigation.GotoDeclarationHandler;
import consulo.annotation.component.ExtensionImpl;

/**
 * The registered go-to-declaration handler: it delegates to the
 * compiler-backed handler while "Use compiler for IDE features" is on, and
 * to the static handler otherwise. When the chosen handler answers nothing,
 * the platform resolves the reference under the caret itself; no handler
 * can switch that off.
 */
@ExtensionImpl
public final class HaxeGotoDeclarationProxy implements GotoDeclarationHandler {

  private final GotoDeclarationHandler staticHandler = new HaxeGotoDeclarationHandler();
  private final GotoDeclarationHandler compilerHandler = new HaxeCompilerGotoDeclarationHandler();

  @Override
  public PsiElement @Nullable [] getGotoDeclarationTargets(@Nullable PsiElement sourceElement, int offset, Editor editor) {
    if (sourceElement == null) return null;
    boolean useCompiler = HaxeCompilerSettings.getInstance(sourceElement.getProject()).usesCompilerNavigation();
    GotoDeclarationHandler handler = useCompiler ? compilerHandler : staticHandler;
    return handler.getGotoDeclarationTargets(sourceElement, offset, editor);
  }
}
