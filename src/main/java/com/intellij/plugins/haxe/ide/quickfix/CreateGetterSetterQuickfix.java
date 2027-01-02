/*
 * Copyright 2017-2017 Ilya Malanin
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
package com.intellij.plugins.haxe.ide.quickfix;

import com.intellij.plugins.haxe.ide.generation.GetterSetterMethodBuilder;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.application.ApplicationManager;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiParserFacade;
import consulo.localize.LocalizeValue;
import consulo.project.Project;

import java.util.List;

public class CreateGetterSetterQuickfix implements LocalQuickFix {
  private final HaxeModuleModel moduleModel;
  private final HaxeClassModel classModel;
  private final HaxeFieldModel field;
  private final Boolean generateGetter;

  public CreateGetterSetterQuickfix(HaxeCommonMembersModel parentModel, HaxeFieldModel field, Boolean generateGetter) {
    if (parentModel instanceof HaxeClassModel classModel) {
      this.classModel = classModel;
      this.moduleModel = null;
    }else if (parentModel instanceof HaxeModuleModel moduleModel) {
      this.classModel = null;
      this.moduleModel = moduleModel;
    }else {
      throw new RuntimeException("Unknown parent for field : " + field.getName());
    }
    this.field = field;
    this.generateGetter = generateGetter;
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of(generateGetter ? "Generate getter" : "Generate setter");
  }


  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    return true;
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    ApplicationManager.getApplication().invokeLater(() -> {
        if (classModel == null && moduleModel == null) return;
        if (classModel != null && classModel.getBodyPsi() == null) return;

        final StringBuilder builder = new StringBuilder();
        GetterSetterMethodBuilder.build(builder, field, generateGetter);

        WriteCommandAction.writeCommandAction(project).run(() ->{
            List<HaxeNamedComponent> elements =
              HaxeElementGenerator.createNamedSubComponentsFromText(project, builder.toString());

            //PsiElement body = classModel != null ? classModel.getBodyPsi() : moduleModel.getBasePsi();
          PsiElement body = field.getBasePsi();
          PsiElement anchor = body.getLastChild();

          PsiElement newLine =  PsiParserFacade.getInstance(project).createWhiteSpaceFromText("\n\n");
          anchor = body.addAfter(newLine, anchor);

            for (PsiElement element : elements) {
              newLine =  PsiParserFacade.getInstance(project).createWhiteSpaceFromText("\n\n");
              anchor = body.addAfter(element, anchor);
              anchor = body.addBefore(newLine, anchor);
            }
        });
      }
    );
  }
}
