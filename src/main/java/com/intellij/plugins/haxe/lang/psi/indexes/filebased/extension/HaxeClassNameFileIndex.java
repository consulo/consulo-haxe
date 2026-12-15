package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeClassNameIndexer;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeModuleModel;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.function.Processor;
import consulo.index.io.DataIndexer;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileContent;
import consulo.index.io.ID;
import org.jspecify.annotations.Nullable;

import java.util.*;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeClassNameFileIndex extends HaxeComponentBaseIndex {
    public static final ID<String, HaxeComponentIndexData> INDEX = ID.create("HaxeClassNameIndex");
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
    public DataIndexer<String, HaxeComponentIndexData, FileContent> getIndexer() {
        return new HaxeClassNameIndexer();
    }

    public static Collection<HaxeComponentIndexData> getValues(String name,
                                                                       Project project,
                                                                       @Nullable GlobalSearchScope scope) {
        return FileBasedIndex.getInstance().getValues(INDEX, name, scope);
    }

    public static Collection<HaxeClass> getByNameFiltered(String name,
                                                          Project project,
                                                          @Nullable GlobalSearchScope scope) {

        List<HaxeClass> classes = new ArrayList<>();

        FileBasedIndex.getInstance().getFilesWithKey(INDEX, Set.of(name),
                new Processor<VirtualFile>() {
                    @Override
                    public boolean process(VirtualFile virtualFile) {
                        PsiFile file = PsiManager.getInstance(project).findFile(virtualFile);
                        if (file instanceof HaxeFile haxeFile) {
                            HaxeModule module = haxeFile.getHaxeModule();
                            if (module != null && module.getModel() instanceof HaxeModuleModel model) {
                                HaxeClassModel aClass = model.getClass(name);
                                if (aClass != null) {
                                    classes.add(aClass.haxeClass);
                                }
                            }

                        }
                        return true; // keep iterating; false stops at the FIRST file and drops every other candidate
                    }
                }, scope);




        return classes;
    }

}
