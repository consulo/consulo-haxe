package com.intellij.plugins.haxe.execution.console;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.scope.DelegatingGlobalSearchScope;
import consulo.language.psi.scope.GlobalSearchScope;

import java.util.List;

/**
 * The console scope of a launch that knows its build: the whole project, with
 * the build's source directories marked as the place name-based lookups try
 * first. Two sibling projects in one IDE project may each hold a
 * {@code Main.hx}; a trace line names only the classpath-relative path, and
 * the build that produced the output is the one that disambiguates it.
 */
public final class HaxeLaunchSearchScope extends DelegatingGlobalSearchScope {

  private final List<VirtualFile> preferredDirectories;

  public HaxeLaunchSearchScope(Project project, List<VirtualFile> preferredDirectories) {
    super(GlobalSearchScope.allScope(project));
    this.preferredDirectories = List.copyOf(preferredDirectories);
  }

  /**
   * The directories a lookup through {@code scope} tries first; empty for a
   * scope with no build behind it.
   * Consulo: upstream unwraps the lazy {@link DelegatingGlobalSearchScope} that IntelliJ's ExecutionSearchScopes puts
   * around the run profile's scope. Consulo hands the scope to the console as is
   * (TextConsoleBuilderFactory#createBuilder(Project, SearchScope)), so there is no wrapper to unwrap.
   */
  public static List<VirtualFile> preferredDirectoriesOf(GlobalSearchScope scope) {
    return scope instanceof HaxeLaunchSearchScope launch ? launch.preferredDirectories : List.of();
  }
}
