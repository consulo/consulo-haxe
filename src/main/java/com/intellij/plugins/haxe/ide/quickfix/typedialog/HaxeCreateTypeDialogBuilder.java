package com.intellij.plugins.haxe.ide.quickfix.typedialog;

import consulo.ide.action.ElementCreator;
import consulo.ide.action.ui.CreateWithTemplatesDialogPanel;
import consulo.ide.action.ui.NewItemPopupUtil;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.application.ReadAction;
import consulo.undoRedo.CommandProcessor;
import consulo.language.editor.WriteCommandAction;
import consulo.module.Module;
import consulo.project.Project;
import consulo.ui.ex.InputValidator;
import consulo.ui.ex.InputValidatorEx;
import consulo.ide.impl.idea.openapi.ui.MessageDialogBuilder;
import consulo.ui.ex.popup.JBPopup;
import consulo.ide.impl.idea.openapi.util.Disposer;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.model.FullyQualifiedInfo;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiPackage;
import consulo.language.psi.scope.GlobalSearchScope;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import consulo.disposer.Disposer;
import consulo.ui.ex.awt.MessageDialogBuilder;


public class HaxeCreateTypeDialogBuilder {

    public static HaxeCreateTypeDialogBuilder createDialog(final Module module, VirtualFile sourceRoot) {
        return new HaxeCreateTypeDialogBuilder(module, sourceRoot);
    }


   private final Project myProject;
   private final Module myModule;
   private final VirtualFile mySourceRoot;

    private String myTitle = HaxeBundle.message("haxe.defaults.popup.title");
    private int numberOfGenerics = 0;
    private String myDefaultText = null;
    private final List<CreateWithTemplatesDialogPanel.TemplatePresentation> myTemplatesList = new ArrayList<>();
    private InputValidator myInputValidator = new HaxeTypeQnameNameValidator();

    @Nullable
    private  BiFunction<? super String, ? super CreateWithTemplatesDialogPanel.TemplatePresentation, Boolean> myKindSelector;

    private HaxeCreateTypeDialogBuilder(Module module, VirtualFile sourceRoot) {
        mySourceRoot = sourceRoot;
        myProject = module.getProject();
        myModule = module;
    }

    public HaxeCreateTypeDialogBuilder setTitle(String title) {
        myTitle = title;
        return this;
    }

    public HaxeCreateTypeDialogBuilder setDefaultText(String text) {
        myDefaultText = text;
        return this;
    }

    public HaxeCreateTypeDialogBuilder addKind(String kind,
                                               @Nullable Icon icon,
                                               String templateName) {

        myTemplatesList.add(new CreateWithTemplatesDialogPanel.TemplatePresentation(kind, icon, templateName));
        return this;
    }


    public <T extends PsiElement> void show(String errorTitle,
                                            @Nullable String selectedItem,
                                            @Nullable BiConsumer<? super T,String> elementConsumer) {


        CreateWithTemplatesDialogPanel contentPanel = new CreateWithTemplatesDialogPanel(selectedItem, myTemplatesList);
        ElementCreator elementCreator = createElementCreator(myModule, errorTitle, contentPanel, numberOfGenerics);
        JBPopup popup = NewItemPopupUtil.createNewItemPopup(myTitle, contentPanel, contentPanel.getNameField());

        if (myDefaultText != null) {
            JTextField textField = contentPanel.getTextField();
            textField.setText(myDefaultText);
            textField.selectAll();
        }

        if (myKindSelector != null) {
            contentPanel.setTemplateSelectorMatcher(myKindSelector);
        }

        contentPanel.setApplyAction(e -> {
            String newElementName = contentPanel.getEnteredName();
            if (StringUtil.isEmptyOrSpaces(newElementName)) return;

            boolean isValid = myInputValidator == null || myInputValidator.canClose(newElementName);

            if (isValid) {
                popup.closeOk(e);
                //noinspection unchecked
                T createdElement = (T) createElement(newElementName, elementCreator);
                if (createdElement != null && elementConsumer != null) {
                    elementConsumer.accept(createdElement, newElementName);
                }
            } else {
                String errorMessage = Optional.ofNullable(myInputValidator)
                        .filter(validator -> validator instanceof InputValidatorEx)
                        .map(validator -> ((InputValidatorEx) validator).getErrorText(newElementName))
                        .orElse(HaxeBundle.message("haxe.defaults.incorrect.name"));
                contentPanel.setError(errorMessage);
            }
        });

        Disposer.register(popup, contentPanel);
        popup.showCenteredInCurrentWindow(myProject);
    }

    private static ElementCreator createElementCreator(Module module, String errorTitle, CreateWithTemplatesDialogPanel contentPanel, int numberOfGenerics) {
        HaxeTypeCreator typeCreator = new HaxeTypeCreator();
        return new ElementCreator(module.getProject(), errorTitle) {
            final int generics = numberOfGenerics;

            @Override
            protected PsiElement [] create(String newName) {
                HaxeFile appendToFile = fileToAppendTypeIn(newName, module);
                String typeQname = contentPanel.getEnteredName();
                String type = contentPanel.getSelectedTemplate();

                PsiElement element = typeCreator.createType(module, typeQname, type, appendToFile, generics);
                return element != null ? new PsiElement[]{element} : PsiElement.EMPTY_ARRAY;
            }

            @Override
            protected String getActionName(String newName) {
                return typeCreator.getActionName(newName, contentPanel.getSelectedTemplate());
            }

            private HaxeFile fileToAppendTypeIn(String newName, Module module) {
                String packageOrModuleName = HaxeResolveUtil.splitQName(newName).first;
                PsiManager psiManager = PsiManager.getInstance(module.getProject());
                GlobalSearchScope projectScope = GlobalSearchScope.moduleScope(module);
                HaxeClass resolve = HaxeResolveUtil.findClassByQName(packageOrModuleName, psiManager, projectScope);
                PsiFile psiFile = resolve == null ? null : resolve.getContainingFile();
                if(psiFile instanceof HaxeFile haxeFile) return haxeFile;
                return null;
            }
        };
    }


    private @Nullable PsiElement createElement(String newElementName, ElementCreator creator) {
        if(!validatePackage(newElementName)) return null;


        PsiElement[] elements = creator.tryCreate(newElementName);
        return elements.length > 0 ? elements[0] : null;
    }

    public void setGenericsCount(int count) {
        numberOfGenerics = count;
    }

    private boolean validatePackage(String newElementName) {
        FullyQualifiedInfo qualifiedInfo = new FullyQualifiedInfo(newElementName);
        String packageName = qualifiedInfo.packageName;

        PsiManager psiManager = PsiManager.getInstance(myProject);
        GlobalSearchScope scope = GlobalSearchScope.moduleScope(myModule);
        PsiPackage packageByQName = HaxeResolveUtil.findPackageByQName(packageName, psiManager, scope);

        if (packageByQName == null) {
            String title = HaxeBundle.message("haxe.quickfix.create.type.missing.package.title");
            String question = HaxeBundle.message("haxe.quickfix.create.type.missing.package.message", packageName);
            MessageDialogBuilder.YesNo createPackageDialog = MessageDialogBuilder.yesNo(title, question);
            boolean ask = ReadAction.computeBlocking(() -> createPackageDialog.ask(myProject));
            if (ask) {
                createHaxePackage(myProject, mySourceRoot, packageName);
                return true;
            } else {
                // missing package, not going to create type
                return false;
            }
        }
        return true;
    }

    /** Creates the package's folder chain under the source root. */
    private void createHaxePackage(Project myProject, VirtualFile sourceRoot, String packageName) {
        CommandProcessor.getInstance().runUndoTransparentAction(() -> {
            WriteCommandAction.writeCommandAction(myProject)
                    .withName(HaxeBundle.message("haxe.quickfix.create.type.create.packages"))
                    .withGlobalUndo()
                    .run(() -> {
                        try {
                            VirtualFile packageFolder = VfsUtil.createDirectoryIfMissing(sourceRoot, packageName.replace('.', '/'));
                            CommandProcessor.getInstance().addAffectedFiles(myProject, packageFolder);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        });
    }
}



