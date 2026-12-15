package com.intellij.plugins.haxe.lang.psi.stubs.index;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubVersions;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StringStubIndexExtension;
import consulo.language.psi.stub.StubIndex;
import consulo.language.psi.stub.StubIndexKey;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeStaticMethodNameStubIndex extends StringStubIndexExtension<HaxeMethod> {

    public static final StubIndexKey<String, HaxeMethod> KEY = StubIndexKey.createIndexKey("haxe.static.member.name");

    @Override
    public int getVersion() {
        return HaxeStubVersions.STUB_VERSION;
    }

    @Override
    public StubIndexKey<String, HaxeMethod> getKey() {
        return KEY;
    }

    public static Collection<HaxeMethod> getByName(String name,
                                                   Project project,
                                                   @Nullable GlobalSearchScope scope) {
        if (DumbService.isDumb(project)) return Collections.emptyList();
        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
        return StubIndex.getElements(KEY, name, project, searchScope, HaxeMethod.class);
    }

}
