package com.intellij.plugins.haxe.lang.psi.indexes.unified;

import consulo.application.progress.ProgressManager;
import consulo.project.DumbService;
import consulo.project.Project;
import com.intellij.plugins.haxe.ide.lookup.indexed.data.HaxeMemberLookupData;
import com.intellij.plugins.haxe.lang.psi.HaxePsiField;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.HaxeStaticFieldNameFileIndex;
import com.intellij.plugins.haxe.lang.psi.stubs.index.HaxeStaticFieldNameStubIndex;
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import com.intellij.plugins.haxe.model.HaxeMemberModel;
import com.intellij.plugins.haxe.model.HaxeModelTarget;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.StubIndex;
import consulo.application.util.function.Processor;
import consulo.language.psi.stub.FileBasedIndex;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class HaxeStaticFieldNameUnifiedIndex {


    public static Collection<String> getAllKeys(Project project) {

        Collection<String> stubKeys = StubIndex.getInstance().getAllKeys(HaxeStaticFieldNameStubIndex.KEY, project);
        Collection<String> fileKeys = FileBasedIndex.getInstance().getAllKeys(HaxeStaticFieldNameFileIndex.INDEX, project);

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
        Collection<HaxePsiField> stubResults = HaxeStaticFieldNameStubIndex.getByName(name, project, searchScope);
        Collection<HaxePsiField> fileResults = HaxeStaticFieldNameFileIndex.getByName(name, project, searchScope);

        ArrayList<HaxePsiField> result = new ArrayList<>(stubResults);
        result.addAll(fileResults);

        return result;
    }



    public static List<HaxeMemberLookupData> getCompletionData(String name,
                                                               Project project,
                                                               @Nullable GlobalSearchScope scope
    ) {

        GlobalSearchScope searchScope = scope != null ? scope : GlobalSearchScope.allScope(project);

        Collection<HaxePsiField> stubResults = HaxeStaticFieldNameStubIndex.getByName(name, project, scope);
        Collection<HaxeComponentIndexData> values = HaxeStaticFieldNameFileIndex.getValues(name, project, scope);

        List<HaxeMemberLookupData> listA = stubResults.stream()
                .filter(LookupUtil::isActiveTarget)
                .filter(m ->  m.isPublic())
                .map(HaxePsiField::getModel)
                .map(HaxeMemberLookupData::new)
                .toList();

        List<HaxeMemberLookupData> listB = values.stream()
                .filter(m -> m.isPublic())
                .filter(indexData ->  LookupUtil.isActiveTarget(indexData, project))
                .map( indexData -> new  HaxeMemberLookupData(indexData, ()->{
                    return resolveModel(indexData.getFqn(), project, scope);
                }))
                .toList();

        ArrayList<HaxeMemberLookupData> result = new ArrayList<>(listA);
        result.addAll(listB);

        return result;
    }



    public static @Nullable HaxeMemberModel resolveModel(FullyQualifiedInfo qualifiedInfo, Project project, @Nullable GlobalSearchScope scope) {
        PsiManager instance = PsiManager.getInstance(project);

        String qualifiedName = qualifiedInfo.getQualifiedName(false);
        PsiElement classOrMemberByQName = HaxeResolveUtil.findClassOrMemberByQName(qualifiedName, instance, scope);
        if (classOrMemberByQName instanceof HaxeModelTarget modelTarget) {
            if(modelTarget.getModel() instanceof HaxeMemberModel model) {
                return model;
            }
        }
        return null;
    }
}
