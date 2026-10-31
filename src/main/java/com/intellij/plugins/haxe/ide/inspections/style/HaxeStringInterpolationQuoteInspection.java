package com.intellij.plugins.haxe.ide.inspections.style;

import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.lang.psi.HaxeStringLiteralExpression;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.editor.annotation.HighlightSeverity;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import com.intellij.plugins.haxe.model.fixer.HaxeSurroundFixer;
import static com.intellij.plugins.haxe.ide.annotator.semantics.HaxeStringTemplateUtils.isSingleQuotesRequired;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/** Interpolation in double-quoted strings, where $ does not interpolate. */
@ExtensionImpl
public class HaxeStringInterpolationQuoteInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeStringInterpolationQuote";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.string.interpolation.quote.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.probable.bugs");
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
    return checkVisitor(holder, HaxeStringLiteralExpression.class, HaxeStringInterpolationQuoteInspection::check);
  }


  public static void check(HaxeStringLiteralExpression psi, HaxeProblemReporter reporter) {
    if (isSingleQuotesRequired(psi)) {
      reporter.problem(HighlightSeverity.WARNING,
                       HaxeBundle.message(
                         "haxe.semantic.inspection.message.expression.that.contains.string.interpolation.should.be.wrapped.with.single.quotes"))
        .range(psi)
        .withFix(HaxeSurroundFixer.replaceQuotesWithSingleQuotes(psi))
        .create();
    }
  }

}
