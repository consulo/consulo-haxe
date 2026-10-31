package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeConstructorNameIndexer;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.model.HaxeModuleModel;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.function.Processor;
import consulo.index.io.DataIndexer;
import consulo.index.io.ID;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileContent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import consulo.annotation.component.ExtensionImpl;


@ExtensionImpl
public class HaxeConstructorFileIndex extends HaxeComponentBaseIndex {
    // Key is FQN string of parent class
    private static final ID<String, HaxeComponentIndexData> INDEX = ID.create("HaxeConstructorIndex");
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
        return new HaxeConstructorNameIndexer();
    }


    public static Collection<HaxeComponentIndexData> getAllValues(Project project, @Nullable GlobalSearchScope scope) {
        FileBasedIndex instance = FileBasedIndex.getInstance();
        return instance.getAllKeys(INDEX, project).stream()
                .flatMap(key -> instance.getValues(INDEX, key, scope).stream())
                .toList();
    }


    public static Collection<HaxeMethod> getConstructors(Project project, GlobalSearchScope searchScope) {
        List<HaxeMethod> elements = new ArrayList<>();

        Collection<String> allKeys = FileBasedIndex.getInstance().getAllKeys(INDEX, project);
        for (String classFqn : allKeys) {
            FileBasedIndex.getInstance().getFilesWithKey(INDEX, Set.of(classFqn),
                    new Processor<VirtualFile>() {
                        @Override
                        public boolean process(VirtualFile virtualFile) {
                            PsiFile file = PsiManager.getInstance(project).findFile(virtualFile);
                            HaxeComponentIndexData data = FileBasedIndex.getInstance().getFileData(INDEX, virtualFile, project).get(classFqn);
                            String className = data.getFqn().getClassName();
                            if (file instanceof HaxeFile haxeFile) {
                                HaxeModule module = haxeFile.getHaxeModule();
                                if (module != null && module.getModel() instanceof HaxeModuleModel model) {
                                    HaxeClassModel aClass = model.getClass(className);
                                    if(aClass != null) {
                                        List<HaxeMethodModel> constructors = aClass.getConstructors(null);
                                        for (HaxeMethodModel constructor : constructors) {
                                            elements.add(constructor.getMethod());
                                        }
                                    }
                                }
                            }
                            return true; // keep iterating; false stops at the FIRST file and drops every other candidate
                        }
                    }, searchScope);
        }
        return elements;
    }

}
