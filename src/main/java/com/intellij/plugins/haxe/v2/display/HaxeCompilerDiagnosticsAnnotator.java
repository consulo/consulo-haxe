package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.intention.IntentionAction;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.annotation.AnnotationBuilder;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.display.protocol.DiagnosticKind;
import com.intellij.plugins.haxe.display.protocol.InitializeResult;
import com.intellij.plugins.haxe.display.protocol.MissingFields;
import com.intellij.plugins.haxe.ide.annotator.semantics.HaxeSyntaxMigrationFixes;
import com.intellij.plugins.haxe.v2.compiler.HaxeLanguageLevel;
import com.intellij.plugins.haxe.v2.compiler.HaxeLanguageLevelUtil;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Error highlighting from the compiler's {@code display/diagnostics}, one
 * request per highlighting pass, carrying the editor buffer when it differs
 * from disk. Covers the problem kinds: compiler and parser errors,
 * deprecation warnings, unresolved identifiers and missing fields. The
 * compiler's suggestions become quick fixes (imports, spelling corrections
 * and the missing members). Unused imports and removable code have their own
 * annotators and toggles. Opt-in on the Haxe Compiler settings page; requires
 * the compilation server and haxe 4.3.5 or newer (the JSON-RPC diagnostics
 * method), or the Haxe 3 display lane.
 */
@ExtensionImpl
public class HaxeCompilerDiagnosticsAnnotator extends HaxeCompilerDiagnosticsAnnotatorBase {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  @Override
  protected boolean isFeatureEnabled(HaxeCompilerSettings settings) {
    return settings.isDiagnosticsErrorsEnabled();
  }

  // Consulo: ExternalAnnotator has no paired batch inspection; kept for the batch inspections' short names
  public String getPairedBatchInspectionShortName() {
    return HaxeCompilerDiagnosticsBatchInspections.ERRORS_SHORT_NAME;
  }

  /** The problem kinds, except warnings the module's language level hides. */
  @Override
  protected boolean handles(PsiFile file, Diagnostic diagnostic) {
    if (!isProblemKind(diagnostic.kind())) return false;
    HaxeLanguageLevel level = HaxeLanguageLevelUtil.getLanguageLevel(file);
    return HaxeDiagnosticMessageFilter.shouldShow(level, connectedHaxeVersion(file), diagnostic);
  }

  /**
   * The problem kinds. Unused imports and removable code have their own
   * annotators. Inactive #if regions are already shown by the define
   * context, so a weak warning per block would only add noise.
   */
  private static boolean isProblemKind(DiagnosticKind kind) {
    return switch (kind) {
      case COMPILER_ERROR, PARSER_ERROR, DEPRECATION_WARNING, UNRESOLVED_IDENTIFIER, MISSING_FIELDS, UNKNOWN -> true;
      case UNUSED_IMPORT, REMOVABLE_CODE, INACTIVE_BLOCK -> false;
    };
  }

  @Override
  protected void annotate(AnnotationHolder holder, PsiFile file, Document document,
                          Diagnostic diagnostic, TextRange range) {
    String message = HaxeDiagnosticsFetcher.messageOf(diagnostic);
    AnnotationBuilder builder = holder.newAnnotation(HaxeDiagnosticsFetcher.severityOf(diagnostic), HaxeCompilerMessages.plainText(message))
      .tooltip(HaxeCompilerMessages.html(message))
      .range(range);
    switch (diagnostic.kind()) {
      case UNRESOLVED_IDENTIFIER -> builder = builder.highlightType(ProblemHighlightType.LIKE_UNKNOWN_SYMBOL);
      case DEPRECATION_WARNING -> builder = builder.highlightType(ProblemHighlightType.LIKE_DEPRECATED);
      default -> {
      }
    }
    IntentionAction modernize = modernizeFixFor(file, diagnostic, range);
    if (modernize != null) {
      builder = builder.withFix(modernize);
    }
    for (IntentionAction fix : compilerFixesFor(document, diagnostic, range)) {
      builder = builder.withFix(fix);
    }
    builder.create();
  }

  /**
   * The compiler's own suggestions as fixes: an import or a spelling
   * correction per unresolved-identifier suggestion, and one fix adding the
   * listed members per missing-fields entry.
   */
  static List<IntentionAction> compilerFixesFor(Document document, Diagnostic diagnostic,
                                               TextRange range) {
    return switch (diagnostic.kind()) {
      case UNRESOLVED_IDENTIFIER -> suggestionFixes(document, diagnostic, range);
      case MISSING_FIELDS -> missingFieldFixes(diagnostic);
      default -> List.of();
    };
  }

  private static List<IntentionAction> suggestionFixes(Document document, Diagnostic diagnostic,
                                                       TextRange range) {
    List<IntentionAction> fixes = new ArrayList<>();
    String currentText = document.getText(range);
    for (Diagnostic.IdentifierSuggestion suggestion : diagnostic.suggestionArgs()) {
      if (suggestion.isImportCandidate()) {
        fixes.add(new HaxeCompilerImportQuickFix(suggestion.name()));
      }
      else {
        String label = HaxeBundle.message("haxe.diagnostics.fix.change.to", suggestion.name());
        fixes.add(new HaxeReplaceRangeQuickFix(label, range, currentText, suggestion.name()));
      }
    }
    return fixes;
  }

  private static List<IntentionAction> missingFieldFixes(Diagnostic diagnostic) {
    MissingFields missing = diagnostic.missingFieldsArg();
    if (missing == null) return List.of();
    List<IntentionAction> fixes = new ArrayList<>();
    for (MissingFields.Entry entry : missing.entries()) {
      fixes.add(new HaxeImplementMissingFieldsQuickFix(missing.typeName(), entry));
    }
    return fixes;
  }

  /**
   * A syntax-migration fix when the diagnostic is a deprecation pointing at a
   * construct with a known modern spelling (@:enum abstract, @:final,
   * @:extern, the renamed std APIs). {@link HaxeDiagnosticMessageFilter}
   * decides what counts as a deprecation, for the filter and this fix alike.
   */
  @Nullable
  private static IntentionAction modernizeFixFor(PsiFile file, Diagnostic diagnostic,
                                                 TextRange range) {
    if (!HaxeDiagnosticMessageFilter.isDeprecationWarning(diagnostic, connectedHaxeVersion(file))) return null;
    return HaxeSyntaxMigrationFixes.modernizeFixAt(file, range);
  }

  /** The haxe version of the server behind the file's context; null without a context or a running server. */
  
  private static InitializeResult.@Nullable SemVer connectedHaxeVersion(PsiFile file) {
    HaxeCompilerDisplayService displayService = HaxeCompilerDisplayService.getInstance(file.getProject());
    VirtualFile virtualFile = file.getOriginalFile().getVirtualFile();
    var context = virtualFile == null ? null : displayService.contextFor(virtualFile);
    return context == null ? null : displayService.connectedHaxeVersion(context);
  }

}
