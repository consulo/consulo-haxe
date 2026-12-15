package com.intellij.plugins.haxe.ide.inspections;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;

import java.util.function.BiConsumer;

/**
 * Base for the plugin's inspections: registration and metadata (display
 * name, group, default level, enabled state, description) live in the
 * {@code <localInspection>} entry in plugin.xml and the standard
 * {@code inspectionDescriptions/<shortName>.html} file — the inspection
 * framework owns toggling and severity. This base carries only the shared
 * visitor plumbing.
 */
public abstract class HaxeInspection extends LocalInspectionTool {

  // Consulo: there is no plugin.xml registration bean to read the level from;
  // every inspection declares it by overriding getDefaultLevel() itself.

  /**
   * The visitor shape most checks share: one element type, one check method
   * reporting through {@link HaxeProblemReporter}. A problem at the severity
   * of {@link #getDefaultLevel()} — the registered default — follows the
   * profile's severity choice; other severities render verbatim.
   */
  protected final <T extends PsiElement> PsiElementVisitor checkVisitor(ProblemsHolder holder,
                                                                        Class<T> elementType,
                                                                        BiConsumer<T, HaxeProblemReporter> check) {
    HaxeProblemReporter reporter = HaxeProblemReporter.of(holder, getDefaultLevel().getSeverity());
    return new PsiElementVisitor() {
      @Override
      public void visitElement(PsiElement element) {
        if (AnnotatorUtil.shouldSkip(element)) return;
        if (elementType.isInstance(element)) {
          check.accept(elementType.cast(element), reporter);
        }
      }
    };
  }
}
