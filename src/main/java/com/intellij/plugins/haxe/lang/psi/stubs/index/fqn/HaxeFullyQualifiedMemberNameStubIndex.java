package com.intellij.plugins.haxe.lang.psi.stubs.index.fqn;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubVersions;
import consulo.language.psi.PsiElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StringStubIndexExtension;
import consulo.language.psi.stub.StubIndex;
import consulo.language.psi.stub.StubIndexKey;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeFullyQualifiedMemberNameStubIndex extends StringStubIndexExtension<PsiElement> {

  public static final StubIndexKey<String, PsiElement> KEY = StubIndexKey.createIndexKey("haxe.member.fqn");

  @Override
  public int getVersion() {
    return HaxeStubVersions.STUB_VERSION;
  }

  @Override
  public StubIndexKey<String, PsiElement> getKey() {
    return KEY;
  }


  public static Collection<PsiElement> getByFqn(String fqn,
                                                Project project,
                                                @Nullable GlobalSearchScope scope) {
    if (DumbService.isDumb(project)) return Collections.emptyList();
    GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
    return StubIndex.getElements(KEY, fqn, project, searchScope, PsiElement.class);
  }
}

