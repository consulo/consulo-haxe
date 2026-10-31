package com.intellij.plugins.haxe.execution.console;

import consulo.annotation.component.ExtensionImpl;
import consulo.execution.ui.console.AnalyzeStackTraceFilter;
import consulo.execution.ui.console.CompositeFilter;
import consulo.execution.ui.console.Filter;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.project.Project;
import jakarta.inject.Inject;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Makes Haxe stack frames and utest failure positions navigable in the Analyze Stack Trace dialog. */
// Consulo: there is no ExceptionFilterFactory in the platform; Analyze Stack Trace consoles pick up AnalyzeStackTraceFilter extensions
@ExtensionImpl
public final class HaxeExceptionFilterFactory implements AnalyzeStackTraceFilter {
  private final CompositeFilter myFilter;

  @Inject
  public HaxeExceptionFilterFactory(Project project) {
    this(project, GlobalSearchScope.allScope(project));
  }

  public HaxeExceptionFilterFactory(Project project, GlobalSearchScope searchScope) {
    myFilter = create(project, searchScope);
  }

  public static CompositeFilter create(Project project, GlobalSearchScope searchScope) {
    List<Filter> filters = List.of(
      new HaxeStackTraceFilter(project, searchScope),
      new HaxeUtestFailureFilter(project, searchScope));
    return new CompositeFilter(project, filters);
  }

  @Override
  public @Nullable Result applyFilter(String line, int entireLength) {
    return myFilter.applyFilter(line, entireLength);
  }
}
