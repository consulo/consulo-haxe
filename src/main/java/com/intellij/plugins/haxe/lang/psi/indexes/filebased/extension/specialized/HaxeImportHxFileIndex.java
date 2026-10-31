package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.specialized;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeSdkInputFilter;
import com.intellij.plugins.haxe.lang.psi.stubs.HaxeStubableFileService;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.function.Processor;
import consulo.index.io.DataIndexer;
import consulo.index.io.ID;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileBasedIndexExtension;
import consulo.language.psi.stub.FileContent;
import consulo.index.io.data.DataExternalizer;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.KeyDescriptor;
import consulo.index.io.VoidDataExternalizer;
import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeImportHxFileIndex extends FileBasedIndexExtension<String, Void> {

    private static final ID<String, Void> INDEX = ID.create("HaxeImportHxIndex");
    private static final int INDEX_VERSION = HaxeIndexUtil.BASE_INDEX_VERSION;


    @Override
    public ID<String, Void> getName() {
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
    public DataExternalizer<Void> getValueExternalizer() {
        return VoidDataExternalizer.INSTANCE;
    }

    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return HaxeSdkInputFilter.INSTANCE;
    }

    @Override
    public DataIndexer<String, Void, FileContent> getIndexer() {
        return new DataIndexer<String, Void, FileContent>() {
            @Override
            public Map<String, Void> map(@NonNull FileContent inputData) {
                if (inputData.getPsiFile() instanceof HaxeFile haxeFile) {
                    if (HaxeStubableFileService.skipFilebasedIndex(haxeFile)) {
                        return Map.of();
                    }
                    if (HaxeFile.isImportHx(haxeFile.getName())) {
                        String packageName = determinePackage(haxeFile);
                        // outside every source root a file has no package, and index storage refuses a null key
                        return packageName == null ? Map.of() : Collections.singletonMap(packageName, null);
                    }
                }

                return Map.of();
            }

            @Nullable
            private static String determinePackage(HaxeFile haxeFile) {
                return haxeFile.getPackageStatement() != null ? haxeFile.getPackageName() : HaxeFile.importHxPackage(haxeFile);
            }
        };
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }

    public static List<HaxeFile> getImportHxForPackage(String name, Project project, GlobalSearchScope scope) {
        List<HaxeFile> haxeImportFiles = new ArrayList<>();

        FileBasedIndex.getInstance().getFilesWithKey(INDEX, Set.of(name),
                new Processor<VirtualFile>() {
                    @Override
                    public boolean process(VirtualFile virtualFile) {
                        PsiFile file = PsiManager.getInstance(project).findFile(virtualFile);
                        if (file instanceof HaxeFile haxeFile) {
                            haxeImportFiles.add(haxeFile);
                        }
                        return true; // keep iterating; false stops at the FIRST file and drops every other candidate
                    }
                }, scope);

        return haxeImportFiles;
    }
}
