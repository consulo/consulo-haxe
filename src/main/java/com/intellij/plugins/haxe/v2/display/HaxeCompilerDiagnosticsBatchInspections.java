package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.HaxeBundle;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * The batch inspections paired with the compiler-diagnostics external
 * annotators ({@code ExternalAnnotator.getPairedBatchInspectionShortName}).
 * The pairing does two things. Inspect Code runs the annotator at all, since
 * it skips unpaired external annotators. And the findings appear under the
 * Haxe inspection group instead of the catch-all "General &gt; Annotator"
 * node. The compiler-settings toggles still decide first: a disabled feature
 * collects nothing in batch mode, just as in the editor.
 */
// TODO Consulo: no ExternalAnnotatorBatchInspection pairing; the inspections only register the settings
//  entries (level, enablement) and Inspect Code does not run the external annotators through them
public final class HaxeCompilerDiagnosticsBatchInspections {

  public static final String ERRORS_SHORT_NAME = "HaxeCompilerDiagnostics";
  public static final String UNUSED_IMPORT_SHORT_NAME = "HaxeCompilerUnusedImport";
  public static final String REMOVABLE_CODE_SHORT_NAME = "HaxeCompilerRemovableCode";

  private HaxeCompilerDiagnosticsBatchInspections() {
  }

}
