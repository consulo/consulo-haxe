package com.intellij.plugins.haxe.v2.buildtools.classpaths;

import consulo.module.ModuleManager;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.content.scope.SearchScope;
import consulo.language.psi.UseScopeEnlarger;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import consulo.language.psi.UseScopeEnlarger;
import consulo.annotation.component.ExtensionImpl;

/**
 * Widens a declaration's use scope by the modules whose external classpaths
 * hold its file ({@link HaxeExternalClasspathStore}): no module dependency
 * links them, so the platform's own use scope would miss their usages.
 */
@ExtensionImpl
public final class HaxeExternalClasspathUseScopeEnlarger extends UseScopeEnlarger {

  @Override
  public @Nullable SearchScope getAdditionalUseScope(PsiElement element) {
    PsiFile psiFile = element.getContainingFile();
    VirtualFile file = psiFile == null ? null : psiFile.getVirtualFile();
    if (file == null) return null;

    Project project = element.getProject();
    ModuleManager moduleManager = ModuleManager.getInstance(project);
    List<String> moduleNames = HaxeExternalClasspathStore.getInstance(project).modulesReaching(file);
    List<GlobalSearchScope> moduleScopes = moduleNames.stream()
      .map(moduleManager::findModuleByName)
      .filter(Objects::nonNull)
      .map(GlobalSearchScope::moduleScope)
      .toList();
    return moduleScopes.isEmpty() ? null : GlobalSearchScope.union(moduleScopes);
  }
}
