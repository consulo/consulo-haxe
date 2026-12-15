package com.intellij.plugins.haxe.ide.quickfix.typedialog;

import consulo.undoRedo.CommandProcessor;
import consulo.module.Module;
import consulo.project.Project;
import consulo.util.lang.Pair;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.ide.HaxeFileTemplateUtil;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiManager;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static com.intellij.plugins.haxe.ide.HaxeFileTemplateUtil.*;
import consulo.language.psi.PsiPackage;

public class HaxeTypeCreator {

    private static final  List<String> GENERIC_NAMES = List.of(
            "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T");

    @Nullable
    PsiElement createType(Module module, String qname, String type, HaxeFile appendToFile, int genericsCount) {
        Project myProject = module.getProject();
        Pair<String, String> splitQName = HaxeResolveUtil.splitQName(qname);
        String packageName = splitQName.first;
        String typeName = splitQName.second;
        String generics = generateGenericsString(genericsCount);
        if (appendToFile != null) {
            return appendType(typeName, generics , type, appendToFile);
        } else {
            AtomicReference<PsiElement> atomicReference = new AtomicReference<>();
            CommandProcessor.getInstance().runUndoTransparentAction(() -> {
                try {
                    PsiManager psiManager = PsiManager.getInstance(myProject);
                    GlobalSearchScope scope = GlobalSearchScope.moduleScope(module);
                    PsiPackage packageByQName = HaxeResolveUtil.findPackageByQName(packageName, psiManager, scope);

                    PsiDirectory[] directories = packageByQName.getDirectories(scope);
                    PsiDirectory directory = directories[0];

                    PsiElement psiElement = HaxeFileTemplateUtil.createType(typeName, generics, packageName, directory, type, HaxeTypeCreator.class.getClassLoader());

                    VirtualFile virtualFile = psiElement.getContainingFile().getVirtualFile();
                    CommandProcessor.getInstance().addAffectedFiles(myProject, virtualFile);

                    atomicReference.set(psiElement);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            return atomicReference.get();
        }
    }

    private String generateGenericsString(int generics) {
        if(generics <1) return "";
        if(generics == 1) return  "<T>";

        List<String> name = new ArrayList<>();
        if (GENERIC_NAMES.size() > generics) {
            for (int i = 0; i < generics; i++) {
                name.add(GENERIC_NAMES.get(i));
            }
        } else {
            for (int i = 0; i < generics; i++) {
                name.add("T" + (i + 1));
            }
        }

        return "<" + String.join(",", name) + ">";
    }

    private PsiElement appendType(String typeName, String generics, String type, HaxeFile appendToFile) {
        Project project = appendToFile.getProject();
        PsiElement element = createTypePsi(project, typeName + generics, type);
        if (element == null) return null;
        PsiElement newLine = appendToFile.addAfter(HaxeElementGenerator.createNewLine(project), appendToFile.getLastChild());
        return appendToFile.addAfter(element, newLine);
    }

    private PsiElement createTypePsi(Project project, String typeName, String type) {
        return switch (type) {
            case CLASS_TEMPLATE -> HaxeElementGenerator.createClass(project, typeName);
            case INTERFACE_TEMPLATE -> HaxeElementGenerator.createInterface(project, typeName);
            case ENUM_TEMPLATE -> HaxeElementGenerator.createEnum(project, typeName);
            case ABSTRACT_TEMPLATE -> HaxeElementGenerator.createAbstract(project, typeName);
            default -> null;
        };
    }


    String getActionName(String name, String templateName) {
        String typeName = HaxeResolveUtil.splitQName(name).second;
        return "create " + typeName;
    }

}

