package com.intellij.plugins.haxe.lang.psi.stubs.index.fqn;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubVersions;
import consulo.language.psi.PsiElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StubIndex;
import consulo.language.psi.stub.StubIndexKey;
import consulo.language.psi.stub.StringStubIndexExtension;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeFullyQualifiedClassNameStubIndex extends StringStubIndexExtension<HaxeClass> {

  public static final StubIndexKey<String, HaxeClass> KEY = StubIndexKey.createIndexKey("haxe.class.fqn");

  @Override
  public int getVersion() {
    return HaxeStubVersions.STUB_VERSION;
  }

  @Override
  public StubIndexKey<String, HaxeClass> getKey() {
    return KEY;
  }

  /**
   * Returns all {@link HaxeClass} elements whose fully qualified name matches {@code fqn}.
   * Returns an empty collection if the index has not been built yet or if called during dumb mode
   * (e.g., from within a file-based index builder).
   */
  public static Collection<HaxeClass> getByFqn(String fqn,
                                                Project project,
                                                @Nullable GlobalSearchScope scope) {
    if (DumbService.isDumb(project)) return Collections.emptyList();
    GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
    return StubIndex.getElements(KEY, fqn, project, searchScope, HaxeClass.class);
  }
}

