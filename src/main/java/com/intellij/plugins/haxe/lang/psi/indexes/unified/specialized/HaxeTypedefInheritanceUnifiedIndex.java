package com.intellij.plugins.haxe.lang.psi.indexes.unified.specialized;

import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.specialized.HaxeClassInheritanceFileIndex;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.specialized.HaxeTypedefInheritanceFileIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.specialized.HaxeClassInheritanceStubIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.specialized.HaxeTypedefInheritanceStubIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class HaxeTypedefInheritanceUnifiedIndex {

    public static List<HaxeClass> getBySuper(String name,
                                          Project project,
                                          @Nullable GlobalSearchScope scope) {
        if (DumbService.isDumb(project)) return Collections.emptyList();

        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
        Collection<HaxeClass> stubResults = HaxeTypedefInheritanceStubIndex.getBySuper(name, project, searchScope);
        Collection<HaxeClass> fileResults = HaxeTypedefInheritanceFileIndex.getBySuper(name, project, searchScope);

        ArrayList<HaxeClass> results = new ArrayList<>(stubResults);
        results.addAll(fileResults);

        return results;
    }


}
