package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.document.Document;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.display.protocol.DiagnosticKind;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.language.psi.PsiFile;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Unused imports reported by the compiler's {@code display/diagnostics},
 * with a quick fix removing the reported range. While its toggle is on, this
 * annotator REPLACES the plugin's own unused-import inspection, which
 * switches itself off. The compiler's post-macro view alone then decides
 * whether an import is used.
 */
@ExtensionImpl
public class HaxeCompilerUnusedImportAnnotator extends HaxeCompilerDiagnosticsAnnotatorBase {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  @Override
  protected boolean isFeatureEnabled(HaxeCompilerSettings settings) {
    return settings.isDiagnosticsUnusedImportsEnabled();
  }

  // Consulo: ExternalAnnotator has no paired batch inspection; kept for the batch inspections' short names
  public String getPairedBatchInspectionShortName() {
    return HaxeCompilerDiagnosticsBatchInspections.UNUSED_IMPORT_SHORT_NAME;
  }

  @Override
  protected boolean handles(PsiFile file, Diagnostic diagnostic) {
    return diagnostic.kind() == DiagnosticKind.UNUSED_IMPORT;
  }

  @Override
  protected void annotate(AnnotationHolder holder, PsiFile file, Document document,
                          Diagnostic diagnostic, TextRange range) {
    String fixName = HaxeBundle.message("haxe.diagnostics.fix.remove.import");
    HaxeReplaceRangeQuickFix fix = new HaxeReplaceRangeQuickFix(fixName, range, document.getText(range), "");
    holder.newAnnotation(HaxeDiagnosticsFetcher.severityOf(diagnostic), HaxeBundle.message("haxe.diagnostics.unused.import"))
      .range(range)
      .highlightType(ProblemHighlightType.LIKE_UNUSED_SYMBOL)
      .withFix(fix)
      .create();
  }
}
