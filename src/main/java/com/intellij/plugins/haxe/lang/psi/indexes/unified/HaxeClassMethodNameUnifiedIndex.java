package com.intellij.plugins.haxe.lang.psi.indexes.unified;

import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.HaxeClassMethodNameFileIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.HaxeClassMethodNameStubIndex;
import consulo.application.progress.ProgressManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.StubIndex;
import consulo.project.DumbService;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;

public class HaxeClassMethodNameUnifiedIndex {
    public static Collection<String> getAllKeys(Project project) {
        Collection<String> stubKeys = StubIndex.getInstance().getAllKeys(HaxeClassMethodNameStubIndex.KEY, project);
        Collection<String> fileKeys = FileBasedIndex.getInstance().getAllKeys(HaxeClassMethodNameFileIndex.INDEX, project);

        Set<String> result = new HashSet<>(stubKeys);
        result.addAll(stubKeys);
        result.addAll(fileKeys);

        return result;
    }


    public static void processElements(String name,
                                       Project project,
                                       @Nullable GlobalSearchScope scope,
                                       Predicate<HaxeMethod> processor
    ) {
        Collection<HaxeMethod> byName = getByName(name, project, scope);
        for (HaxeMethod method : byName) {
            ProgressManager.checkCanceled();
            if (!processor.test(method)) {
                return;
            }
        }
    }

    public static Collection<HaxeMethod> getByName(String name, Project project, @Nullable GlobalSearchScope scope) {
        if (DumbService.isDumb(project)) return Collections.emptyList();

        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
        Collection<HaxeMethod> stubResults = HaxeClassMethodNameStubIndex.getByName(name, project, searchScope);
        Collection<HaxeMethod> fileResults = HaxeClassMethodNameFileIndex.getByName(name, project, searchScope);

        List<HaxeMethod> result = new ArrayList<>(stubResults);
        result.addAll(fileResults);

        return result;
    }
}
