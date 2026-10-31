package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.inspection.LocalInspectionTool;
import com.intellij.codeInspection.ex.ExternalAnnotatorBatchInspection;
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
public final class HaxeCompilerDiagnosticsBatchInspections {

  public static final String ERRORS_SHORT_NAME = "HaxeCompilerDiagnostics";
  public static final String UNUSED_IMPORT_SHORT_NAME = "HaxeCompilerUnusedImport";
  public static final String REMOVABLE_CODE_SHORT_NAME = "HaxeCompilerRemovableCode";

  private HaxeCompilerDiagnosticsBatchInspections() {
  }

  @ExtensionImpl
  public static class Errors extends LocalInspectionTool implements ExternalAnnotatorBatchInspection {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public Language getLanguage() {
      return HaxeLanguage.INSTANCE;
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.inspections.compiler.diagnostics.name");
    }

    @Override
    public LocalizeValue getGroupDisplayName() {
      return HaxeBundle.messageValue("inspections.group.compiler.diagnostics");
    }

    @Override
    public HighlightDisplayLevel getDefaultLevel() {
      return HighlightDisplayLevel.ERROR;
    }

    @Override
    public boolean isEnabledByDefault() {
      return true;
    }

    @Override
    public String getShortName() {
      return ERRORS_SHORT_NAME;
    }
  }

  @ExtensionImpl
  public static class UnusedImport extends LocalInspectionTool implements ExternalAnnotatorBatchInspection {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public Language getLanguage() {
      return HaxeLanguage.INSTANCE;
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.inspections.compiler.unused.import.name");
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
    public String getShortName() {
      return UNUSED_IMPORT_SHORT_NAME;
    }
  }

  @ExtensionImpl
  public static class RemovableCode extends LocalInspectionTool implements ExternalAnnotatorBatchInspection {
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
    public String getShortName() {
      return REMOVABLE_CODE_SHORT_NAME;
    }
  }
}
