package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.specialized;

import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.externalizer.HaxeComponentListExternalizer;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeClassInheritanceIndexer;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeTypedefInheritanceIndexer;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeSdkInputFilter;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.index.io.DataIndexer;
import consulo.index.io.ID;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileBasedIndexExtension;
import consulo.language.psi.stub.FileContent;
import consulo.index.io.data.DataExternalizer;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.KeyDescriptor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeTypedefInheritanceFileIndex extends  FileBasedIndexExtension<String, List<HaxeComponentIndexData>> {

    private static final ID<String, List<HaxeComponentIndexData>> INDEX = ID.create("HaxeTypedefClassIndex");
    private static final int INDEX_VERSION = HaxeIndexUtil.BASE_INDEX_VERSION;

    @Override
    public ID<String, List<HaxeComponentIndexData>> getName() {
        return INDEX;
    }

    @Override
    public int getVersion() {
        return INDEX_VERSION;
    }

    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return HaxeSdkInputFilter.INSTANCE;
    }

    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }

    @Override
    public DataIndexer<String, List<HaxeComponentIndexData>, FileContent> getIndexer() {
        return new HaxeTypedefInheritanceIndexer();
    }

    @Override
    public DataExternalizer<List<HaxeComponentIndexData>> getValueExternalizer() {
        return new HaxeComponentListExternalizer();
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }

    public static Collection<HaxeClass> getBySuper(String name, Project project, GlobalSearchScope searchScope) {

        List<HaxeClass> results = new ArrayList<>();

        List<List<HaxeComponentIndexData>> files = FileBasedIndex.getInstance().getValues(INDEX, name, searchScope);
        PsiManager psiManager = PsiManager.getInstance(project);
        for (List<HaxeComponentIndexData> infoList : files) {
            for (HaxeComponentIndexData info : infoList) {
                String qualifiedName = info.getFqn().getQualifiedName(true);
                final HaxeClass subClass = HaxeResolveUtil.findClassByQName( qualifiedName , psiManager, searchScope);
                if (subClass != null) {
                    results.add(subClass);
                }
            }
        }

        return results;
    }
}
