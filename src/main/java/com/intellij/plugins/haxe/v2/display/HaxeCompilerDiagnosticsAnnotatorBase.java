package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.annotation.AnnotationBuilder;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.ExternalAnnotator;
import consulo.document.Document;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.scheme.InspectionManager;
import consulo.language.editor.intention.IntentionAction;
import consulo.language.editor.intention.IntentionWrapper;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import lombok.CustomLog;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Base class of the compiler-diagnostics external annotators. An annotator
 * runs only while both the master compiler-diagnostics switch and its own
 * toggle are on. It collects the request under the read lock, fetches the
 * diagnostics without the lock, and then annotates every diagnostic it
 * handles whose range still fits the document. Subclasses supply their
 * toggle, their paired batch inspection, the diagnostics they handle and the
 * annotation itself.
 * <p>
 * Consulo: there is no ExternalAnnotatorBatchInspection pairing, so the paired
 * batch inspections call {@link #checkFileInBatch} themselves; subclasses
 * describe each annotation as a {@link Finding}, which becomes an editor
 * annotation here and a problem descriptor in Inspect Code.
 */
@CustomLog
abstract class HaxeCompilerDiagnosticsAnnotatorBase
  extends ExternalAnnotator<HaxeDiagnosticsFetcher.Request, List<Diagnostic>> {

  /**
   * One annotation of a handled diagnostic. A null tooltip shows the message;
   * a null highlight type follows the severity.
   */
  protected record Finding(HighlightSeverity severity,
                           String message,
                           @Nullable String tooltip,
                           TextRange range,
                           @Nullable ProblemHighlightType highlightType,
                           List<IntentionAction> fixes) {
  }

  /** Whether this annotator's own toggle is on; it counts only under the master switch. */
  protected abstract boolean isFeatureEnabled(HaxeCompilerSettings settings);

  /** Whether this annotator renders the diagnostic in {@code file}. */
  protected abstract boolean handles(PsiFile file, Diagnostic diagnostic);

  /** Describes the annotation for a handled diagnostic at its document range. */
  protected abstract Finding describe(PsiFile file, Document document, Diagnostic diagnostic, TextRange range);

  @Override

  public final HaxeDiagnosticsFetcher.@Nullable Request collectInformation(PsiFile file, Editor editor, boolean hasErrors) {
    boolean enabled = isEnabled(file);
    if (log.isDebugEnabled()) {
      log.debug(getClass().getSimpleName() + " pass for " + file.getName() + ": enabled=" + enabled);
    }
    return enabled ? HaxeDiagnosticsFetcher.collect(file, editor) : null;
  }

  /** Batch (Inspect Code) entry, reached through the paired inspection. */
  @Override

  public final HaxeDiagnosticsFetcher.@Nullable Request collectInformation(PsiFile file) {
    return isEnabled(file) ? HaxeDiagnosticsFetcher.collect(file) : null;
  }

  @Override
  @Nullable
  public final List<Diagnostic> doAnnotate(HaxeDiagnosticsFetcher.Request request) {
    return HaxeDiagnosticsFetcher.fetch(request);
  }

  @Override
  public final void apply(PsiFile file, @Nullable List<Diagnostic> diagnostics, AnnotationHolder holder) {
    List<Finding> findings = findings(file, diagnostics);
    for (Finding finding : findings) {
      AnnotationBuilder builder = holder.newAnnotation(finding.severity(), LocalizeValue.of(finding.message())).range(finding.range());
      if (finding.tooltip() != null) {
        builder = builder.tooltip(LocalizeValue.of(finding.tooltip()));
      }
      if (finding.highlightType() != null) {
        builder = builder.highlightType(finding.highlightType());
      }
      for (IntentionAction fix : finding.fixes()) {
        builder = builder.withFix(fix);
      }
      builder.create();
    }
  }

  /**
   * What ExternalAnnotatorBatchInspection does upstream: the batch pass of this
   * annotator over {@code file}, as problem descriptors; null when the
   * annotator is disabled or the compiler did not answer.
   */
  public final ProblemDescriptor @Nullable [] checkFileInBatch(PsiFile file, InspectionManager manager) {
    HaxeDiagnosticsFetcher.Request request = collectInformation(file);
    if (request == null) return null;
    List<Finding> findings = findings(file, doAnnotate(request));
    if (findings.isEmpty()) return null;

    List<ProblemDescriptor> problems = new ArrayList<>(findings.size());
    for (Finding finding : findings) {
      ProblemHighlightType highlightType = finding.highlightType() != null
                                           ? finding.highlightType()
                                           : ProblemHighlightType.from(finding.severity());
      LocalQuickFix[] fixes = finding.fixes().stream()
        .map(fix -> fix instanceof LocalQuickFix quickFix ? quickFix : new IntentionWrapper(fix, file))
        .toArray(LocalQuickFix[]::new);
      problems.add(manager.newProblemDescriptor(LocalizeValue.of(finding.message()))
                     .range(file, finding.range())
                     .highlightType(highlightType)
                     .onTheFly(false)
                     .withFixes(fixes)
                     .create());
    }
    return problems.toArray(ProblemDescriptor[]::new);
  }

  private List<Finding> findings(PsiFile file, @Nullable List<Diagnostic> diagnostics) {
    if (diagnostics == null) return List.of();
    Document document = file.getViewProvider().getDocument();
    if (document == null) return List.of();
    List<Finding> findings = new ArrayList<>();
    for (Diagnostic diagnostic : diagnostics) {
      if (!handles(file, diagnostic)) continue;
      TextRange range = HaxeDiagnosticsFetcher.toTextRange(document, diagnostic.range());
      if (range == null) continue;
      findings.add(describe(file, document, diagnostic, range));
    }
    if (log.isDebugEnabled()) {
      log.debug(getClass().getSimpleName() + " annotated " + findings.size() + " of " + diagnostics.size()
                + " diagnostics in " + file.getName());
    }
    return findings;
  }

  private boolean isEnabled(PsiFile file) {
    HaxeCompilerSettings settings = HaxeCompilerSettings.getInstance(file.getProject());
    return settings.isCompilerDiagnosticsEnabled() && isFeatureEnabled(settings);
  }
}
