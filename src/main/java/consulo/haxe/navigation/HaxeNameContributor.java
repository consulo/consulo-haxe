/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package consulo.haxe.navigation;

import consulo.application.util.function.Processor;
import consulo.content.scope.SearchScope;
import consulo.ide.navigation.ChooseByNameContributorEx;
import consulo.language.psi.search.FindSymbolParameters;
import consulo.language.psi.stub.IdFilter;
import consulo.navigation.NavigationItem;
import consulo.project.Project;
import consulo.project.content.scope.ProjectAwareSearchScope;
import org.jspecify.annotations.Nullable;

/**
 * Bridges upstream's name contributors, written against getNames / getItemsByName,
 * to Consulo's processor-based contributor API.
 */
public interface HaxeNameContributor extends ChooseByNameContributorEx {
  @Override
  String[] getNames(Project project, boolean includeNonProjectItems);

  @Override
  NavigationItem[] getItemsByName(String name, String pattern, Project project, boolean includeNonProjectItems);

  @Override
  default void processNames(Processor<String> processor, SearchScope scope, @Nullable IdFilter filter) {
    if (!(scope instanceof ProjectAwareSearchScope projectScope)) return;
    Project project = projectScope.getProject();
    if (project == null) return;
    for (String name : getNames(project, projectScope.isSearchInLibraries())) {
      if (!processor.process(name)) return;
    }
  }

  @Override
  default void processElementsWithName(String name, Processor<NavigationItem> processor, FindSymbolParameters parameters) {
    for (NavigationItem item : getItemsByName(name, parameters.getCompletePattern(), parameters.getProject(), parameters.isSearchInLibraries())) {
      if (!processor.process(item)) return;
    }
  }
}
