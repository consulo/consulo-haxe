package com.intellij.plugins.haxe.v2.testing;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.search.FilenameIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

/**
 * Finds the PSI file behind a COMPILE-RELATIVE source path from a test
 * reporter's position info ({@code test/CalculatorTest.hx}) — the compiler
 * prints paths as it saw them, relative to the compile's working directory,
 * so the project file is matched by path suffix.
 */
public final class HaxeTestFileLocation {

  private HaxeTestFileLocation() {
  }

  @Nullable
  public static PsiFile find(Project project,
                             GlobalSearchScope scope,
                             String compileRelativePath) {
    String normalized = compileRelativePath.replace('\\', '/');
    String simpleName = normalized.substring(normalized.lastIndexOf('/') + 1);
    for (VirtualFile candidate : FilenameIndex.getVirtualFilesByName(project, simpleName, scope)) {
      if (candidate.getPath().endsWith("/" + normalized) || candidate.getPath().equals(normalized)) {
        return PsiManager.getInstance(project).findFile(candidate);
      }
    }
    return null;
  }
}
