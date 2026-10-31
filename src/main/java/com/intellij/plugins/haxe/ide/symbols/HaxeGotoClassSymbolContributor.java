
package com.intellij.plugins.haxe.ide.symbols;

import consulo.haxe.navigation.HaxeNameContributor;
import consulo.ide.navigation.GotoSymbolContributor;
import consulo.ide.navigation.ChooseByNameContributor;
import consulo.navigation.NavigationItem;
import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.indexes.unified.HaxeClassNameUnifiedIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.util.collection.ArrayUtil;

import java.util.*;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeGotoClassSymbolContributor implements GotoSymbolContributor, HaxeNameContributor {


  @Override
  public String[] getNames(final Project project, final boolean includeNonProjectItems) {
    if (DumbService.isDumb(project)) return ArrayUtil.EMPTY_STRING_ARRAY;
    Collection<String> AllClasses = HaxeClassNameUnifiedIndex.getAllKeys(project);
    return ArrayUtil.toStringArray(AllClasses);
  }

  @Override
  public NavigationItem[] getItemsByName(final String name,
                                         final String pattern,
                                         final Project project,
                                         final boolean includeNonProjectItems) {
    if (DumbService.isDumb(project)) return NavigationItem.EMPTY_NAVIGATION_ITEM_ARRAY;
    final GlobalSearchScope scope = includeNonProjectItems ? GlobalSearchScope.allScope(project) : GlobalSearchScope.projectScope(project);

    final List<HaxeComponentName> result = new ArrayList<>();

    Collection<HaxeClass> haxeClasses = HaxeClassNameUnifiedIndex.getByNameFiltered(name, project, scope);
    for (HaxeClass cls : haxeClasses) {
      HaxeComponentName cn = cls.getComponentName();
      if (cn != null) result.add(cn);
    }

    return result.toArray(NavigationItem.EMPTY_NAVIGATION_ITEM_ARRAY);
  }
}
