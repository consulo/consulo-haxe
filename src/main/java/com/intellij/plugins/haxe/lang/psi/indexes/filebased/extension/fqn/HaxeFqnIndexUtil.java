package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension.fqn;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.model.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.function.Processor;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.index.io.ID;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class HaxeFqnIndexUtil {


    static HaxeModuleModel resolveModule(ID<String, HaxeComponentIndexData> index, String qName, Project project, @Nullable GlobalSearchScope scope) {
        AtomicReference<HaxeModuleModel> reference = new AtomicReference<>();
        FileBasedIndex.getInstance().getFilesWithKey(index, Set.of(qName),
                new Processor<VirtualFile>() {
                    @Override
                    public boolean process(VirtualFile virtualFile) {
                        // the index can list files deleted before this read action;
                        // findFile would throw on them rather than return null
                        if (!virtualFile.isValid()) return true;
                        PsiFile file = PsiManager.getInstance(project).findFile(virtualFile);

                        if (file instanceof HaxeFile haxeFile
                            && haxeFile.getModule() instanceof HaxeModule module
                            && module.getModel() instanceof HaxeModuleModel moduleModel) {
                            reference.set(moduleModel);
                            return false;
                        }
                        return true;
                    }
                }, scope);
        return reference.get();
    }

    static boolean findAndAddMember(FullyQualifiedInfo fqn, List<PsiElement> results, HaxeBaseMemberModel member) {
        if(member != null && !fqn.hasParameterName()) {
            results.add(member.getBasePsi());
            return true;
        }
        return false;
    }

    static boolean findAndAddParameter(FullyQualifiedInfo fqn, List<PsiElement> results, HaxeMethodModel methodModel) {
        List<HaxeParameterModel> parameters = methodModel.getParameters();
        for (HaxeParameterModel parameter : parameters) {
            if(fqn.getParameterName().equals(parameter.getName())) {
                results.add(parameter.getBasePsi());
                return true;
            }
        }
        return false;
    }
}
