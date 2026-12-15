package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.specialized;

import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.HaxeComponentBaseIndex;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeModuleInPackageIndexer;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.index.io.DataIndexer;
import consulo.index.io.ID;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileContent;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.KeyDescriptor;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeModulesInPackageIndex extends HaxeComponentBaseIndex {

    private static final ID<String, HaxeComponentIndexData> INDEX = ID.create("HaxeModulesInPackageIndex");
    private static final int INDEX_VERSION = HaxeIndexUtil.BASE_INDEX_VERSION;

    @Override
    public int getVersion() {
        return INDEX_VERSION;
    }


    @Override
    public ID<String, HaxeComponentIndexData> getName() {
        return INDEX;
    }


    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }



    @Override
    public DataIndexer<String, HaxeComponentIndexData, FileContent> getIndexer() {
        return new HaxeModuleInPackageIndexer();
    }


    public static Collection<HaxeComponentIndexData> getModulesInPackage(String name, Project project, @Nullable GlobalSearchScope scope) {
        return FileBasedIndex.getInstance().getValues(INDEX, name, scope);
    }


}
