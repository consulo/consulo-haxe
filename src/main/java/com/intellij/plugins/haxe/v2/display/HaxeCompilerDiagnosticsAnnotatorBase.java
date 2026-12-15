package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.ExternalAnnotator;
import consulo.document.Document;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.display.protocol.Diagnostic;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.language.psi.PsiFile;
import lombok.CustomLog;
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
 */
@CustomLog
abstract class HaxeCompilerDiagnosticsAnnotatorBase
  extends ExternalAnnotator<HaxeDiagnosticsFetcher.Request, List<Diagnostic>> {

  /** Whether this annotator's own toggle is on; it counts only under the master switch. */
  protected abstract boolean isFeatureEnabled(HaxeCompilerSettings settings);

  /** Whether this annotator renders the diagnostic in {@code file}. */
  protected abstract boolean handles(PsiFile file, Diagnostic diagnostic);

  /** Creates the annotation for a handled diagnostic at its document range. */
  protected abstract void annotate(AnnotationHolder holder, PsiFile file, Document document,
                                   Diagnostic diagnostic, TextRange range);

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
    if (diagnostics == null) return;
    Document document = file.getViewProvider().getDocument();
    if (document == null) return;
    int annotated = 0;
    for (Diagnostic diagnostic : diagnostics) {
      if (!handles(file, diagnostic)) continue;
      TextRange range = HaxeDiagnosticsFetcher.toTextRange(document, diagnostic.range());
      if (range == null) continue;
      annotate(holder, file, document, diagnostic, range);
      annotated++;
    }
    if (log.isDebugEnabled()) {
      log.debug(getClass().getSimpleName() + " annotated " + annotated + " of " + diagnostics.size()
                + " diagnostics in " + file.getName());
    }
  }

  private boolean isEnabled(PsiFile file) {
    HaxeCompilerSettings settings = HaxeCompilerSettings.getInstance(file.getProject());
    return settings.isCompilerDiagnosticsEnabled() && isFeatureEnabled(settings);
  }
}
