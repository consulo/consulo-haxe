/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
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
package com.intellij.plugins.haxe.ide.inspections.unused;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.scheme.InspectionManager;
import consulo.language.editor.intention.preview.IntentionPreviewInfo;
import consulo.language.editor.refactoring.ImportOptimizer;
import consulo.application.ApplicationManager;
import consulo.undoRedo.CommandProcessor;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.HaxeImportOptimizer;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeImportStatement;
import com.intellij.plugins.haxe.util.HaxeImportUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.localize.LocalizeValue;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * Created by fedorkorotkov.
 */
@ExtensionImpl
public class HaxeUnusedImportInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeUnusedImport";
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.declaration.redundancy");
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }


  /** Doubles as the problem message on the descriptors below. */
  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspection.unused.import.name");
  }

  @Nullable
  @Override
  public ProblemDescriptor[] checkFile(PsiFile file, InspectionManager manager, boolean isOnTheFly) {
    if (!(file instanceof HaxeFile)) return null;
    HaxeCompilerSettings settings = HaxeCompilerSettings.getInstance(file.getProject());
    // the compiler's unused-import annotator owns this while its toggle is on
    if (settings.isCompilerDiagnosticsEnabled() && settings.isDiagnosticsUnusedImportsEnabled()) return null;
    // an import.hx imports on behalf of the modules in its folder and below, so nothing in it is unused by itself
    if (HaxeFile.isImportHx(file.getName())) return null;

    List<HaxeImportStatement> unusedImports = HaxeImportUtil.findUnusedImports(file);
    if (unusedImports.isEmpty()) {
      return ProblemDescriptor.EMPTY_ARRAY;
    }
    final List<ProblemDescriptor> result = new ArrayList<>();
    for (HaxeImportStatement haxeImportStatement : unusedImports) {
      result.add(manager.createProblemDescriptor(
        haxeImportStatement,
        TextRange.from(0, haxeImportStatement.getTextLength()),
        getDisplayName().get(),
        ProblemHighlightType.LIKE_UNUSED_SYMBOL,
        isOnTheFly,
        OPTIMIZE_IMPORTS_FIX
      ));
    }

    return ArrayUtil.toObjectArray(result, ProblemDescriptor.class);
  }

  private static final LocalQuickFix OPTIMIZE_IMPORTS_FIX = new LocalQuickFix() {
    @Override
    public LocalizeValue getName() {
      return HaxeBundle.messageValue("haxe.fix.optimize.imports");
    }

    @Override
    public void applyFix(Project project, ProblemDescriptor descriptor) {
      PsiElement psiElement = descriptor.getPsiElement();
      invoke(project, psiElement.getContainingFile());
    }

    @Override
    public IntentionPreviewInfo generatePreview(Project project, ProblemDescriptor previewDescriptor) {
      return IntentionPreviewInfo.EMPTY;
    }

    public void invoke(final Project project, PsiFile file) {
      ImportOptimizer optimizer = new HaxeImportOptimizer();
      final Runnable runnable = optimizer.processFile(file);
      ApplicationManager.getApplication().runWriteAction(new Runnable() {
        public void run() {
          CommandProcessor.getInstance().executeCommand(project, runnable, getName().get(), this);
        }
      });
    }
  };


}
