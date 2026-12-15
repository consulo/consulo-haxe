package com.intellij.plugins.haxe.lang.psi.indexes.unified;

import consulo.application.progress.ProgressManager;
import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxePsiField;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.HaxeClassFieldNameFileIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.HaxeClassFieldNameStubIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StubIndex;
import consulo.application.util.function.Processor;
import consulo.language.psi.stub.FileBasedIndex;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class HaxeClassFieldNameUnifiedIndex {


    public static Collection<String> getAllKeys(Project project) {

        Collection<String> stubKeys = StubIndex.getInstance().getAllKeys(HaxeClassFieldNameStubIndex.KEY, project);
        Collection<String> fileKeys = FileBasedIndex.getInstance().getAllKeys(HaxeClassFieldNameFileIndex.INDEX, project);

        Set<String> result = new HashSet<>(stubKeys);
        result.addAll(stubKeys);
        result.addAll(fileKeys);

        return result;
    }


    public static void processElements(String name,
                                       Project project,
                                       @Nullable GlobalSearchScope scope,
                                       Processor<HaxePsiField> processor
    ) {
        Collection<HaxePsiField> byName = getByName(name, project, scope);
        for (HaxePsiField field : byName) {
            ProgressManager.checkCanceled();
            if (!processor.process(field)) {
                return;
            }
        }

    }

    public static Collection<HaxePsiField> getByName(String name,
                                                   Project project,
                                                   @Nullable GlobalSearchScope scope) {

        if (DumbService.isDumb(project)) return Collections.emptyList();

        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);
        Collection<HaxePsiField> stubResults = HaxeClassFieldNameStubIndex.getByName(name, project, searchScope);
        Collection<HaxePsiField> fileResults = HaxeClassFieldNameFileIndex.getByName(name, project, searchScope);

        ArrayList<HaxePsiField> result = new ArrayList<>(stubResults);
        result.addAll(fileResults);

        return result;
    }


}
