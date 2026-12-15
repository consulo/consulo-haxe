package com.intellij.plugins.haxe.lang.psi.stubs.index.specialized;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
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

/**
 * Specialized index for import.hx files, key is package, and value is file
 */
@ExtensionImpl
public class HaxeImportHxStubIndex extends StringStubIndexExtension<HaxeFile> {

    public static final StubIndexKey<String, HaxeFile> KEY = StubIndexKey.createIndexKey("haxe.import_hx.name");

    @Override
    public int getVersion() {
        return HaxeStubVersions.STUB_VERSION;
    }

    @Override
    public StubIndexKey<String, HaxeFile> getKey() {
        return KEY;
    }

    public static Collection<HaxeFile> getImportHxForPackage(String packageName,
                                                                                    Project project,
                                                                                    @Nullable GlobalSearchScope scope) {
        if (DumbService.isDumb(project)) return Collections.emptyList();
        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
        return StubIndex.getElements(HaxeImportHxStubIndex.KEY, packageName, project, scope, HaxeFile.class);
    }
}
