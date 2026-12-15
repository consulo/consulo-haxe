package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.psi.PsiElementVisitor;

// Consulo: top-level - the component binding generator does not handle nested classes (was HaxeCompilerDiagnosticsBatchInspections.*)
@ExtensionImpl
public class HaxeCompilerRemovableCodeBatchInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.compiler.removable.code.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.compiler.diagnostics");
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return HaxeCompilerDiagnosticsBatchInspections.batchVisitor(holder, isOnTheFly, HaxeCompilerRemovableCodeAnnotator::new);
  }

  @Override
  public String getShortName() {
    return HaxeCompilerDiagnosticsBatchInspections.REMOVABLE_CODE_SHORT_NAME;
  }
}
