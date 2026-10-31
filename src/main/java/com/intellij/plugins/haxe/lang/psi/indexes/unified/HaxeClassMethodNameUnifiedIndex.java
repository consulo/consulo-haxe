package com.intellij.plugins.haxe.lang.psi.indexes.unified;

import consulo.application.progress.ProgressManager;
import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.HaxeClassMethodNameFileIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.HaxeClassMethodNameStubIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StubIndex;
import consulo.application.util.function.Processor;
import consulo.language.psi.stub.FileBasedIndex;
import org.jspecify.annotations.Nullable;

import java.util.*;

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
                                       Processor<HaxeMethod> processor
    ) {
        Collection<HaxeMethod> byName = getByName(name, project, scope);
        for (HaxeMethod method : byName) {
            ProgressManager.checkCanceled();
            if (!processor.process(method)) {
                return;
            }
        }

    }

    public static Collection<HaxeMethod> getByName(String name,
                                                   Project project,
                                                   @Nullable GlobalSearchScope scope) {

        if (DumbService.isDumb(project)) return Collections.emptyList();

        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
        Collection<HaxeMethod> stubResults = HaxeClassMethodNameStubIndex.getByName(name, project, searchScope);
        Collection<HaxeMethod> fileResults = HaxeClassMethodNameFileIndex.getByName(name, project, searchScope);

        ArrayList<HaxeMethod> result = new ArrayList<>(stubResults);
        result.addAll(fileResults);

        return result;
    }

}
