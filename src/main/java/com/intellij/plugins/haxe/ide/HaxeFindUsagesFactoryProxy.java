package com.intellij.plugins.haxe.ide;

import jakarta.inject.Inject;
import consulo.find.FindUsagesHandler;
import consulo.find.FindUsagesHandlerFactory;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeDefineContextService;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerFindUsagesHandler;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerNavigationService;
import consulo.language.psi.PsiElement;
import consulo.annotation.component.ExtensionImpl;
import consulo.ui.annotation.RequiredUIAccess;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * The registered Find Usages factory: it hands out the compiler-backed
 * handler while "Use compiler for IDE features" is on, and the static
 * handler otherwise. Identifier highlighting asks for a handler on every
 * caret move, so it always gets the static one. A file the compiler cannot
 * serve gets no handler at all, and the notification explains why.
 */
@ExtensionImpl
public final class HaxeFindUsagesFactoryProxy extends FindUsagesHandlerFactory {

  private final Project project;
  private final HaxeFindUsagesHandlerFactory staticFactory;

  @Inject
  public HaxeFindUsagesFactoryProxy(Project project) {
    this.project = project;
    this.staticFactory = new HaxeFindUsagesHandlerFactory(project);
  }

  @Override
  public boolean canFindUsages(PsiElement element) {
    return staticFactory.canFindUsages(element);
  }

  @Override
  public FindUsagesHandler createFindUsagesHandler(PsiElement element, boolean forHighlightUsages) {
    boolean useCompiler = !forHighlightUsages && HaxeCompilerSettings.getInstance(project).usesCompilerFindUsages();
    if (!useCompiler) return staticFactory.createFindUsagesHandler(element, forHighlightUsages);
    if (!canFindUsages(element)) return FindUsagesHandler.NULL_HANDLER;

    VirtualFile virtualFile = HaxeDefineContextService.physicalFileOf(element.getContainingFile());
    // a light file (a generated preview) belongs to no build the compiler could answer for
    if (virtualFile == null) return staticFactory.createFindUsagesHandler(element, false);
    if (!HaxeCompilerNavigationService.getInstance(project).ensureAvailable(virtualFile)) return FindUsagesHandler.NULL_HANDLER;
    PsiElement target = HaxeFindUsagesUtil.getTargetElement(element);
    return new HaxeCompilerFindUsagesHandler(target != null ? target : element);
  }

  @Override
  @RequiredUIAccess
  public CompletableFuture<@Nullable FindUsagesHandler> createFindUsagesHandlerAsync(PsiElement element, boolean forHighlightUsages) {
    boolean useCompiler = !forHighlightUsages && HaxeCompilerSettings.getInstance(project).usesCompilerFindUsages();
    if (useCompiler) return CompletableFuture.completedFuture(createFindUsagesHandler(element, false));
    return staticFactory.createFindUsagesHandlerAsync(element, forHighlightUsages);
  }
}
