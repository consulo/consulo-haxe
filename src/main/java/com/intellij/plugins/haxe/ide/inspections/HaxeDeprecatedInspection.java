/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2016 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.ide.inspections;

import consulo.language.editor.inspection.scheme.InspectionManager;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.annotator.HaxeAnnotatingVisitor;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeMethodDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import consulo.language.psi.PsiFile;
import consulo.haxe.java.psi.PsiIdentifier;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import consulo.localize.LocalizeValue;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * Created by Usievaład Čorny on 04.04.2016.
 **/
@ExtensionImpl
public class HaxeDeprecatedInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.name");
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspection.deprecated.symbol");
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public String getShortName() {
    return "HaxeDeprecatedSymbol";
  }

  @Nullable
  @Override
  public ProblemDescriptor[] checkFile(PsiFile file, final InspectionManager manager, final boolean isOnTheFly) {
    if (!(file instanceof HaxeFile)) return null;
    final List<ProblemDescriptor> result = new ArrayList<ProblemDescriptor>();
    new HaxeAnnotatingVisitor() {
      @Override
      protected void handleDeprecatedCallExpression(HaxeReferenceExpression referenceExpression) {
        PsiIdentifier identifier = referenceExpression.getIdentifier();
        result.add(manager.createProblemDescriptor(
          identifier,
          TextRange.from(0, identifier.getTextLength()),
          getDisplayName().get(),
          ProblemHighlightType.LIKE_DEPRECATED,
          isOnTheFly
        ));
      }
    }.visitFile(file);
    return ArrayUtil.toObjectArray(result, ProblemDescriptor.class);
  }
}