/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.ide.actions;

import consulo.ide.action.CreateFileFromTemplateDialog;
import consulo.ide.action.CreateTemplateInPackageAction;
import consulo.dataContext.DataContext;
import consulo.language.editor.LangDataKeys;
import consulo.module.Module;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.HaxeFileTemplateUtil;
import com.intellij.plugins.haxe.util.HaxeModuleDetection;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.ContainerUtil;

import javax.swing.*;
import java.util.Set;
import consulo.ide.action.CreateTemplateInPackageAction;
import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.module.content.ProjectFileIndex;
import consulo.localize.LocalizeValue;

/**
 * @author: Fedor.Korotkov
 */
@ActionImpl(id = "Haxe.NewHaxeClass", parents = @ActionParentRef(@ActionRef(id = "NewGroup")))
public class CreateClassAction extends CreateTemplateInPackageAction<PsiFile> {

  public CreateClassAction() {
    // Consulo: "in source only" replaces upstream's JPS source-root types
    super(HaxeBundle.messageValue("action.create.new.class"), HaxeBundle.messageValue("action.create.new.class"), icons.HaxeIcons.HAXE_LOGO, true);
  }

  @Override
  protected boolean isAvailable(DataContext dataContext) {
    final Module module = dataContext.getData(Module.KEY);
    return super.isAvailable(dataContext) && module != null && HaxeModuleDetection.isHaxeModule(module);
  }

  @Override
  protected PsiElement getNavigationElement(PsiFile createdElement) {
    return createdElement.getNavigationElement();
  }

  @Override
  protected boolean checkPackageExists(PsiDirectory directory) {
    return ProjectFileIndex.getInstance(directory.getProject()).getPackageNameByDirectory(directory.getVirtualFile()) != null;
  }

  @Override
  protected LocalizeValue getActionName(PsiDirectory directory, String newName, String templateName) {
    return HaxeBundle.messageValue("progress.creating.class", newName);
  }

  @Override
  protected void buildDialog(Project project, PsiDirectory directory, CreateFileFromTemplateDialog.Builder builder) {
    builder.setTitle(HaxeBundle.messageValue("action.create.new.class"));
    HaxeFileTemplateUtil.addTemplateKinds(HaxeFileTemplateUtil.getApplicableTemplates(project),
                                          (shortName, icon, templateName) -> builder.addKind(LocalizeValue.of(shortName), icon, templateName));
  }

  @Override
  protected PsiFile doCreate(PsiDirectory dir, String className, String templateName) throws IncorrectOperationException {
    String packageName = ProjectFileIndex.getInstance(dir.getProject()).getPackageNameByDirectory(dir.getVirtualFile());
    try {
      return createClass(className, packageName, dir, templateName).getContainingFile();
    }
    catch (Exception e) {
      throw new IncorrectOperationException(e.getMessage());
    }
  }

  private static PsiElement createClass(String className, String packageName, PsiDirectory directory, final String templateName)
    throws Exception {
    return HaxeFileTemplateUtil.createType(className, "", packageName, directory, templateName, CreateClassAction.class.getClassLoader());
  }
}
