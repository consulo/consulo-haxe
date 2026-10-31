package com.intellij.plugins.haxe.execution.console;

import consulo.execution.ui.console.CompositeFilter;
import com.intellij.execution.filters.ExceptionFilterFactory;
import consulo.execution.ui.console.Filter;
import consulo.project.Project;
import consulo.language.psi.scope.GlobalSearchScope;

import java.util.List;
import java.util.Objects;
import consulo.annotation.component.ExtensionImpl;

/** Makes Haxe stack frames and utest failure positions navigable in the Analyze Stack Trace dialog. */
@ExtensionImpl
public final class HaxeExceptionFilterFactory implements ExceptionFilterFactory {

  @Override
  public Filter create(GlobalSearchScope searchScope) {
    return create(Objects.requireNonNull(searchScope.getProject()), searchScope);
  }

  @Override
  public Filter create(Project project, GlobalSearchScope searchScope) {
    List<Filter> filters = List.of(
      new HaxeStackTraceFilter(project, searchScope),
      new HaxeUtestFailureFilter(project, searchScope));
    return new CompositeFilter(project, filters);
  }
}
