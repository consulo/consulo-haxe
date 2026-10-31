package com.intellij.plugins.haxe.lang.psi.stubs.index.specialized;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubVersions;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StubIndex;
import consulo.language.psi.stub.StubIndexKey;
import consulo.language.psi.stub.StringStubIndexExtension;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import consulo.annotation.component.ExtensionImpl;

/**
 * Specialized used to find inheritance faster. (see HaxeInheritanceDefinitionsSearcher)
 */
@ExtensionImpl
public class HaxeClassInheritanceStubIndex extends StringStubIndexExtension<HaxeClass> {

  public static final StubIndexKey<String, HaxeClass> KEY = StubIndexKey.createIndexKey("haxe.class.superclass");

  @Override
  public int getVersion() {
    return HaxeStubVersions.STUB_VERSION;
  }

  @Override
  public StubIndexKey<String, HaxeClass> getKey() {
    return KEY;
  }

  /**
   * Returns all {@link HaxeClass} elements that extend or implement a type with the given simple name.
   * Note: super type names in stubs are stored as simple names, not fully qualified names.
   * Returns an empty collection if the index has not been built yet or if called during dumb mode.
   */
  public static Collection<HaxeClass> getBySuper(String superName,
                                                  Project project,
                                                  @Nullable GlobalSearchScope scope) {
    if (DumbService.isDumb(project)) return Collections.emptyList();
    GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
    return StubIndex.getElements(KEY, superName, project, searchScope, HaxeClass.class);
  }
}

