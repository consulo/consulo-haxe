package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer.HaxeStaticMethodNameIndexer;
import com.intellij.plugins.haxe.model.HaxeBaseMemberModel;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.model.HaxeModuleModel;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.function.Processor;
import consulo.index.io.DataIndexer;
import consulo.index.io.ID;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileContent;
import org.jspecify.annotations.Nullable;

import java.util.*;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeStaticMethodNameFileIndex extends HaxeComponentBaseIndex {
    public static final ID<String, HaxeComponentIndexData> INDEX = ID.create("HaxeStaticMethodNameIndex");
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
        return new HaxeStaticMethodNameIndexer();
    }

    public static Collection<HaxeComponentIndexData> getValues(String name,
                                                               Project project,
                                                               @Nullable GlobalSearchScope scope) {
        return FileBasedIndex.getInstance().getValues(INDEX, name, scope);
    }

    public static Collection<HaxeMethod> getByName(String name,
                                                   Project project,
                                                   @Nullable GlobalSearchScope scope) {


        List<HaxeMethod> elements = new ArrayList<>();
        PsiManager instance = PsiManager.getInstance(project);
        List<HaxeComponentIndexData> values = FileBasedIndex.getInstance().getValues(INDEX, name, scope);
        for (HaxeComponentIndexData value : values) {
            String qualifiedName = value.getFqn().getQualifiedName(false);
            PsiElement classOrMemberByQName = HaxeResolveUtil.findClassOrMemberByQName(qualifiedName, instance, scope);
            if(classOrMemberByQName instanceof HaxeMethod method) {
                elements.add(method);
            }
        }

        return elements;
    }


}
