package com.intellij.plugins.haxe.v2.display;

import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;

import java.util.function.Supplier;

/**
 * The batch inspections paired with the compiler-diagnostics external
 * annotators ({@code ExternalAnnotator.getPairedBatchInspectionShortName}).
 * The pairing does two things. Inspect Code runs the annotator at all, since
 * it skips unpaired external annotators. And the findings appear under the
 * Haxe inspection group instead of the catch-all "General &gt; Annotator"
 * node. The compiler-settings toggles still decide first: a disabled feature
 * collects nothing in batch mode, just as in the editor.
 * <p>
 * Consulo: there is no ExternalAnnotatorBatchInspection, so each inspection
 * runs its annotator's batch pass itself ({@link #batchVisitor}); on the fly
 * the annotator alone reports, as upstream.
 */
public final class HaxeCompilerDiagnosticsBatchInspections {

  public static final String ERRORS_SHORT_NAME = "HaxeCompilerDiagnostics";
  public static final String UNUSED_IMPORT_SHORT_NAME = "HaxeCompilerUnusedImport";
  public static final String REMOVABLE_CODE_SHORT_NAME = "HaxeCompilerRemovableCode";

  private HaxeCompilerDiagnosticsBatchInspections() {
  }

  /** Inspect Code's visitor for a paired inspection: the annotator's findings for each Haxe file; nothing on the fly. */
  static PsiElementVisitor batchVisitor(ProblemsHolder holder,
                                        boolean isOnTheFly,
                                        Supplier<? extends HaxeCompilerDiagnosticsAnnotatorBase> annotator) {
    if (isOnTheFly) return PsiElementVisitor.EMPTY_VISITOR;
    return new PsiElementVisitor() {
      @Override
      @RequiredReadAction
      public void visitFile(PsiFile file) {
        if (!(file instanceof HaxeFile)) return;
        ProblemDescriptor[] problems = annotator.get().checkFileInBatch(file, holder.getManager());
        if (problems == null) return;
        for (ProblemDescriptor problem : problems) {
          holder.registerProblem(problem);
        }
      }
    };
  }
}
