package com.intellij.plugins.haxe.ide.inspections.members;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import consulo.language.psi.PsiElementVisitor;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import consulo.language.editor.annotation.HighlightSeverity;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/** Property accessor identifiers must be one of get/set/null/default/never/dynamic. */
@ExtensionImpl
public class HaxePropertyAccessorValidInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxePropertyAccessorValid";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.property.accessor.valid.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.validity.issues");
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
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return checkVisitor(holder, HaxeFieldDeclaration.class, HaxePropertyAccessorValidInspection::checkPropertyAccessorValid);
  }
  public static void checkPropertyAccessorValid(final HaxeFieldDeclaration var, final HaxeProblemReporter reporter) {
    HaxeFieldModel field = (HaxeFieldModel)var.getModel();
    if (!field.isProperty()) return;
// TODO: Bug here.  (set,get) are being marked as errors.
    // an accessor parsed as a reference expression is the pre-4.0 custom
    // accessor-method-name form, not a misplaced keyword: valid below 4.0,
    // flagged as removed at 4.0+ by HaxeLanguageFeatureAnnotator
    if (field.getGetterPsi() != null && field.getGetterPsi().getReferenceExpression() == null
        && !field.getGetterType().isValidGetAccessor()) {
      reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.invalid.getter.accessor"))
        .range(field.getGetterPsi())
        .create();
    }

    if (field.getSetterPsi() != null && field.getSetterPsi().getReferenceExpression() == null
        && !field.getSetterType().isValidSetAccessor()) {
      reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.invalid.setter.accessor"))
        .range(field.getSetterPsi())
        .create();
    }
  }

}
