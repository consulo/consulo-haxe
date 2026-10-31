package com.intellij.plugins.haxe.ide.symbols;

import consulo.haxe.navigation.HaxeNameContributor;
import consulo.ide.navigation.GotoSymbolContributor;
import consulo.ide.navigation.ChooseByNameContributor;
import consulo.navigation.NavigationItem;
import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.HaxePsiField;
import com.intellij.plugins.haxe.lang.psi.indexes.unified.*;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.util.collection.ArrayUtil;

import java.util.*;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeGotoMethodSymbolContributor implements GotoSymbolContributor, HaxeNameContributor {

  @Override
  public String[] getNames(final Project project, final boolean includeNonProjectItems) {
    if (DumbService.isDumb(project)) return ArrayUtil.EMPTY_STRING_ARRAY;
    final Set<String> result = new LinkedHashSet<>();

    for (String name : HaxeClassMethodNameUnifiedIndex.getAllKeys(project)) {
      // ignoring constructors
      if (!"new".equals(name)) {
        result.add(name);
      }
    }

    result.addAll(HaxeStaticMethodNameUnifiedIndex.getAllKeys(project));
    result.addAll(HaxeModuleMethodNameUnifiedIndex.getAllKeys(project));

    return ArrayUtil.toStringArray(result);
  }

  @Override
  public NavigationItem[] getItemsByName(final String name,
                                         final String pattern,
                                         final Project project,
                                         final boolean includeNonProjectItems) {
    if (DumbService.isDumb(project)) return NavigationItem.EMPTY_NAVIGATION_ITEM_ARRAY;
    final GlobalSearchScope scope = includeNonProjectItems ? GlobalSearchScope.allScope(project) : GlobalSearchScope.projectScope(project);

    final List<HaxeComponentName> result = new ArrayList<>();

    if (!"new".equals(name)) {
      for (HaxeMethod method : HaxeClassMethodNameUnifiedIndex.getByName(name, project, scope)) {
        HaxeComponentName cn = method.getComponentName();
        if (cn != null) result.add(cn);
      }
    }

    for (HaxeMethod method : HaxeStaticMethodNameUnifiedIndex.getByName( name, project, scope)) {
      HaxeComponentName cn = method.getComponentName();
      if (cn != null) result.add(cn);
    }

    for (HaxeMethod method : HaxeModuleMethodNameUnifiedIndex.getByName( name, project, scope)) {
      HaxeComponentName cn = method.getComponentName();
      if (cn != null) result.add(cn);
    }

    return result.toArray(NavigationItem.EMPTY_NAVIGATION_ITEM_ARRAY);
  }
}
