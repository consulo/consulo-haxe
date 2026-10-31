package com.intellij.plugins.haxe.lang.psi.stubs.index.specialized;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubVersions;
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StringStubIndexExtension;
import consulo.language.psi.stub.StubIndex;
import consulo.language.psi.stub.StubIndexKey;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import consulo.annotation.component.ExtensionImpl;

/**
 * Specialized index with only constructor methods used for Completion after "new" keywords
 */
@ExtensionImpl
public class HaxeConstructorStubIndex extends StringStubIndexExtension<HaxeMethod> {

    // Key is FQN string of parent class
    public static final StubIndexKey<String, HaxeMethod> KEY = StubIndexKey.createIndexKey("haxe.constructors.name");



    @Override
    public int getVersion() {
        return HaxeStubVersions.STUB_VERSION;
    }

    @Override
    public StubIndexKey<String, HaxeMethod> getKey() {
        return KEY;
    }

    public static HaxeMethod getConstructor(FullyQualifiedInfo qualifiedInfo, Project project, @Nullable GlobalSearchScope scope) {
        if (DumbService.isDumb(project)) return null;
        String key = qualifiedInfo.getQualifiedName(true);
        Collection<HaxeMethod> elements = StubIndex.getElements(KEY, key, project, scope, HaxeMethod.class);
        if(!elements.isEmpty()) {
            return elements.iterator().next();
        }
        return null;
    }

    public static Collection<HaxeMethod> getConstructors(Project project, @Nullable GlobalSearchScope scope) {
        if (DumbService.isDumb(project)) return Collections.emptyList();
        Collection<String> allKeys = StubIndex.getInstance().getAllKeys(KEY, project);
        return allKeys.stream()
                .flatMap( classFqn ->  StubIndex.getElements(KEY, classFqn, project, scope, HaxeMethod.class).stream())
                .toList();
    }
}
