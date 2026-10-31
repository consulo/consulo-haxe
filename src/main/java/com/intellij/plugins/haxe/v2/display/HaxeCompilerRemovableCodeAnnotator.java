package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.document.Document;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.display.protocol.DiagnosticKind;
import com.intellij.plugins.haxe.display.protocol.Range;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.language.psi.PsiFile;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Unused code reported by the compiler's {@code display/diagnostics}: unused
 * local variables and local functions. The compiler reports no unused fields
 * or methods. The quick fix removes the range given in the diagnostic's
 * arguments, which may be wider than the highlighted range. When haxe 5
 * supplies {@code newCode}, the fix replaces the range with it instead.
 * While its toggle is on, this annotator REPLACES the plugin's unused
 * local-variable and local-function inspections, which switch themselves off.
 */
@ExtensionImpl
public class HaxeCompilerRemovableCodeAnnotator extends HaxeCompilerDiagnosticsAnnotatorBase {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  @Override
  protected boolean isFeatureEnabled(HaxeCompilerSettings settings) {
    return settings.isDiagnosticsRemovableCodeEnabled();
  }

  // Consulo: ExternalAnnotator has no paired batch inspection; kept for the batch inspections' short names
  public String getPairedBatchInspectionShortName() {
    return HaxeCompilerDiagnosticsBatchInspections.REMOVABLE_CODE_SHORT_NAME;
  }

  @Override
  protected boolean handles(PsiFile file, Diagnostic diagnostic) {
    return diagnostic.kind() == DiagnosticKind.REMOVABLE_CODE;
  }

  @Override
  protected void annotate(AnnotationHolder holder, PsiFile file, Document document,
                          Diagnostic diagnostic, TextRange range) {
    TextRange removal = removalRange(document, diagnostic, range);
    String message = messageOf(diagnostic);
    holder.newAnnotation(HaxeDiagnosticsFetcher.severityOf(diagnostic), HaxeCompilerMessages.plainText(message))
      .tooltip(HaxeCompilerMessages.html(message))
      .range(range)
      .highlightType(ProblemHighlightType.LIKE_UNUSED_SYMBOL)
      .withFix(fixFor(diagnostic, document, removal))
      .create();
  }

  private static HaxeReplaceRangeQuickFix fixFor(Diagnostic diagnostic, Document document,
                                                 TextRange removal) {
    String newCode = diagnostic.newCodeArg();
    String label = newCode != null
                   ? HaxeBundle.message("haxe.diagnostics.fix.replace.code")
                   : HaxeBundle.message("haxe.diagnostics.fix.remove.code");
    return new HaxeReplaceRangeQuickFix(label, removal, document.getText(removal), newCode != null ? newCode : "");
  }

  private static String messageOf(Diagnostic diagnostic) {
    String description = diagnostic.descriptionArg();
    return description.isBlank() ? HaxeBundle.message("haxe.diagnostics.generic") : description;
  }

  /** The removal range from the diagnostic's arguments when it still fits the document, else the highlighted range. */
  private static TextRange removalRange(Document document, Diagnostic diagnostic,
                                        TextRange highlighted) {
    Range fromArgs = diagnostic.removableRangeArg();
    if (fromArgs == null) return highlighted;
    TextRange converted = HaxeDiagnosticsFetcher.toTextRange(document, fromArgs);
    return converted != null ? converted : highlighted;
  }
}
