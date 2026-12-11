/*
 * Copyright 2000-2013 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.ide.index;

import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponent;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.content.scope.SearchScope;
import consulo.index.io.DataIndexer;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.ID;
import consulo.index.io.KeyDescriptor;
import consulo.index.io.data.DataExternalizer;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileBasedIndexExtension;
import consulo.language.psi.stub.FileContent;
import consulo.project.Project;
import consulo.util.lang.Pair;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.annotation.Nonnull;

import java.util.*;
import java.util.function.Predicate;

/**
 * @author Fedor.Korotkov
 */
@ExtensionImpl
public class HaxeComponentIndex extends FileBasedIndexExtension<String, HaxeClassInfo> {
    public static final ID<String, HaxeClassInfo> HAXE_COMPONENT_INDEX = ID.create("HaxeComponentIndex");
    private static final int INDEX_VERSION = 5;
    private final DataIndexer<String, HaxeClassInfo, FileContent> myIndexer = new MyDataIndexer();
    private final DataExternalizer<HaxeClassInfo> myExternalizer = new HaxeClassInfoExternalizer();

    @Nonnull
    @Override
    public ID<String, HaxeClassInfo> getName() {
        return HAXE_COMPONENT_INDEX;
    }

    @Override
    public int getVersion() {
        return INDEX_VERSION;
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }

    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return new EnumeratorStringDescriptor();
    }

    @Override
    public DataExternalizer<HaxeClassInfo> getValueExternalizer() {
        return myExternalizer;
    }

    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return HaxeSdkInputFilter.INSTANCE;
    }

    @Nonnull
    @Override
    public DataIndexer<String, HaxeClassInfo, FileContent> getIndexer() {
        return myIndexer;
    }

    @RequiredReadAction
    public static List<HaxeComponent> getItemsByName(String name, Project project, SearchScope searchScope) {
        Collection<VirtualFile> files = FileBasedIndex.getInstance().getContainingFiles(HAXE_COMPONENT_INDEX, name, searchScope);
        List<HaxeComponent> result = new ArrayList<>();
        for (VirtualFile vFile : files) {
            PsiFile file = PsiManager.getInstance(project).findFile(vFile);
            if (file == null || file.getFileType() != HaxeFileType.HAXE_FILE_TYPE) {
                continue;
            }
            HaxeComponent component = HaxeResolveUtil.findComponentDeclaration(file, name);
            if (component != null) {
                result.add(component);
            }
        }
        return result;
    }

    public static void processAll(Project project, Predicate<Pair<String, HaxeClassInfo>> processor, GlobalSearchScope scope) {
        Collection<String> keys = getNames(project);
        for (String key : keys) {
            List<HaxeClassInfo> values = FileBasedIndex.getInstance().getValues(HAXE_COMPONENT_INDEX, key, scope);
            for (HaxeClassInfo value : values) {
                Pair<String, HaxeClassInfo> pair = Pair.create(key, value);
                if (!processor.test(pair)) {
                    return;
                }
            }
        }
    }

    public static Collection<String> getNames(Project project) {
        return FileBasedIndex.getInstance().getAllKeys(HAXE_COMPONENT_INDEX, project);
    }

    private static class MyDataIndexer implements DataIndexer<String, HaxeClassInfo, FileContent> {
        @Override
        @Nonnull
        public Map<String, HaxeClassInfo> map(FileContent inputData) {
            PsiFile psiFile = inputData.getPsiFile();
            List<HaxeClass> classes = HaxeResolveUtil.findComponentDeclarations(psiFile);
            if (classes.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<String, HaxeClassInfo> result = new HashMap<>(classes.size());
            for (HaxeClass haxeClass : classes) {
                if (haxeClass.getName() == null) {
                    continue;
                }
                Pair<String, String> packageAndName = HaxeResolveUtil.splitQName(haxeClass.getQualifiedName());
                HaxeClassInfo info = new HaxeClassInfo(packageAndName.getFirst(), HaxeComponentType.typeOf(haxeClass));
                result.put(packageAndName.getSecond(), info);
            }
            return result;
        }
    }
}
