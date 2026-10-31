package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.fqn;

import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.HaxeComponentBaseIndex;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeFullyQualifiedNameIndexer;
import com.intellij.plugins.haxe.model.*;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.index.io.DataIndexer;
import consulo.index.io.ID;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileContent;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.KeyDescriptor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.fqn.HaxeFqnIndexUtil.resolveModule;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeFullyQualifiedClassNameIndex extends HaxeComponentBaseIndex {

    private static final ID<String, HaxeComponentIndexData> INDEX = ID.create("HaxeFullyQualifiedClassNameIndex");
    private static final int INDEX_VERSION = HaxeIndexUtil.BASE_INDEX_VERSION;


    @Override
    public ID<String, HaxeComponentIndexData> getName() {
        return INDEX;
    }

    @Override
    public int getVersion() {
        return INDEX_VERSION;
    }

    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }


    @Override
    public DataIndexer<String, HaxeComponentIndexData, FileContent> getIndexer() {
        return new HaxeFullyQualifiedNameIndexer(HaxeFullyQualifiedNameIndexer.CollectType.TYPES);
    }


    public static Collection<String> getAllKeys(Project project) {
        return FileBasedIndex.getInstance().getAllKeys(INDEX, project);
    }

    public static Collection<HaxeClass> getByFqn(String name, Project project, @Nullable GlobalSearchScope scope) {

        List<HaxeClass> results = new ArrayList<>();
        List<HaxeComponentIndexData> values = FileBasedIndex.getInstance().getValues(INDEX, name, scope);

        for (HaxeComponentIndexData value : values) {
            FullyQualifiedInfo fqn = value.getFqn();
            HaxeModuleModel moduleModel = resolveModule(INDEX, name, project, scope);

            if (moduleModel == null) continue;

            HaxeClassModel aClass = moduleModel.getClass(fqn.className);
            if (aClass != null) {
                results.add(aClass.haxeClass);
            }
        }
        return results;
    }
}
