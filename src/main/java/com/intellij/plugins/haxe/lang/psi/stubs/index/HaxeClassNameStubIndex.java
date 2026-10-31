package com.intellij.plugins.haxe.lang.psi.stubs.index;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubVersions;
import consulo.language.psi.PsiFile;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StubIndex;
import consulo.language.psi.stub.StubIndexKey;
import consulo.language.psi.stub.StringStubIndexExtension;
import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.Collection;
import java.util.Collections;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeClassNameStubIndex extends StringStubIndexExtension<HaxeClass> {

  public static final StubIndexKey<String, HaxeClass> KEY = StubIndexKey.createIndexKey("haxe.class.name");

  @Override
  public int getVersion() {
    return HaxeStubVersions.STUB_VERSION;
  }


  @Override
  public StubIndexKey<String, HaxeClass> getKey() {
    return KEY;
  }

  public static Collection<HaxeClass> getByName(String name,
                                                 Project project,
                                                 @Nullable GlobalSearchScope scope) {
    if (DumbService.isDumb(project)) return Collections.emptyList();
    GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
    return StubIndex.getElements(KEY, name, project, searchScope, HaxeClass.class);
  }

  // removing platform-specific classes from the result as we don't want to show "String" for every platform we can target.
  // TODO Maybe we should make a custom index instead of filtering every time ?
  public static Collection<HaxeClass> getByNameFiltered(String name,
                                                        Project project,
                                                        @Nullable GlobalSearchScope scope) {
    if (DumbService.isDumb(project)) return Collections.emptyList();
    GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
    return StubIndex.getElements(KEY, name, project, searchScope, HaxeClass.class).stream()
            .filter(HaxeClassNameStubIndex::removeNotTargeted)
            .toList();
  }

  private static boolean removeNotTargeted(@NonNull HaxeClass haxeClass) {
    PsiFile containingFile = haxeClass.getContainingFile();
    if (HaxeIndexUtil.fileBelongToPlatformSpecificStd(containingFile)) {
      return false;
    }

    if (HaxeIndexUtil.belongToPlatformNotTargeted(containingFile)) {
      return false;
    }

    return true;
  }
}

