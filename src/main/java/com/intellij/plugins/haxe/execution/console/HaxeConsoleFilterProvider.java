package com.intellij.plugins.haxe.execution.console;

import consulo.execution.ui.console.ConsoleFilterProviderEx;
import consulo.execution.ui.console.Filter;
import consulo.project.Project;
import com.intellij.plugins.haxe.config.HaxeProjectSettings;
import consulo.language.psi.scope.GlobalSearchScope;

import java.util.ArrayList;
import java.util.List;
import consulo.annotation.component.ExtensionImpl;
import consulo.content.scope.SearchScope;

/**
 * The console filters that turn Haxe positions into links. The scope is the
 * console's own: a launch hands over a {@link HaxeLaunchSearchScope}, so a
 * trace line resolves against the build that produced it first.
 */
@ExtensionImpl
public class HaxeConsoleFilterProvider implements ConsoleFilterProviderEx {

  @Override
  public Filter [] getDefaultFilters(Project project) {
    return getDefaultFilters(project, GlobalSearchScope.allScope(project));
  }

  @Override
  public Filter [] getDefaultFilters(Project project, SearchScope scope) {
    List<Filter> filters = new ArrayList<>();
    // Consulo: the provider receives a plain SearchScope
    GlobalSearchScope globalScope = scope instanceof GlobalSearchScope gs ? gs : GlobalSearchScope.allScope(project);

    if (HaxeProjectSettings.getInstance(project).getDetectCodeReferencesInConsole()) {
      filters.add(new HaxeCompilerMessageFilter(project, globalScope));
      filters.add(new HaxeStackTraceFilter(project, globalScope));
      filters.add(new HaxeUtestFailureFilter(project, globalScope));
    }
    return filters.toArray(Filter[]::new);
  }
}
