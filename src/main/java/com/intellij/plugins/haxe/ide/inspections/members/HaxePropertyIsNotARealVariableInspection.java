package com.intellij.plugins.haxe.ide.inspections.members;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.editor.annotation.HighlightSeverity;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.util.HaxeExpressionUtil;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.model.fixer.HaxeFixer;
import consulo.language.psi.util.PsiTreeUtil;
import static com.intellij.plugins.haxe.lang.psi.HaxePsiModifier.IS_VAR_META;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * Properties without physical storage: initializers on them, and reads/writes
 * from their own accessors.
 */
@ExtensionImpl
public class HaxePropertyIsNotARealVariableInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxePropertyIsNotARealVariable";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.property.is.not.a.real.variable.name");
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
    HaxeProblemReporter reporter = HaxeProblemReporter.of(holder, getDefaultLevel().getSeverity());
    return new PsiElementVisitor() {
      @Override
      public void visitElement(PsiElement element) {
        if (AnnotatorUtil.shouldSkip(element)) return;
        if (element instanceof HaxeFieldDeclaration field) {
          checkPropertyIsNotRealVariable(field, reporter);
        }
        else if (element instanceof HaxeReferenceExpression reference) {
          checkAccessorFieldAccess(reference, reporter);
        }
      }
    };
  }
  public static void checkPropertyIsNotRealVariable(final HaxeFieldDeclaration var, final HaxeProblemReporter reporter) {
    HaxeFieldModel field = (HaxeFieldModel)var.getModel();
    if (!field.isProperty() || field.isFinal()) return;
    final HaxeDocumentModel document = field.getDocument();
    final HaxeVarInit initializerPsi = field.getInitializerPsi();
    if (!field.isRealVar() && null != initializerPsi) {

      HaxeProblemReporter.Problem builder =
        reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.property.not.real.variable.cannot.initialize"))
          .range(initializerPsi)
          .withFix(removeInitFix(document, initializerPsi))
          .withFix(addIsVarFix(field));

      if (field.getSetterPsi() != null) {
        builder.withFix(makeSetterNullFix(field, document));
      }

      builder.create();
    }
  }

  /** Not-a-real-variable fields must not be read/written from their own accessors. */
  public static void checkAccessorFieldAccess(final HaxeReferenceExpression expression, final HaxeProblemReporter reporter) {
    checkFieldAccessFromGetterSetter(reporter, expression);
  }

  private static void checkFieldAccessFromGetterSetter(HaxeProblemReporter reporter, HaxeReferenceExpression expression) {
    if(expression.getParent() instanceof HaxeType) return;
    // chained expressions are skipped - only self references matter
    // and updating other instances should be allowed
    // TODO: this also (incorrectly?) skips this check for `this.property`
    if(expression.getChildren().length > 1) return;
    HaxeMethodDeclaration method = PsiTreeUtil.getParentOfType(expression, HaxeMethodDeclaration.class);
    if(method != null) {
      PsiElement resolve = expression.resolve();
      if(resolve instanceof HaxeFieldDeclaration fieldDeclaration) {
        HaxeFieldModel fieldModel = (HaxeFieldModel)fieldDeclaration.getModel();
        if(fieldModel.isRealVar()) return;
        HaxeMethodModel methodModel = method.getModel();
        boolean inGetterMethod = fieldModel.getGetterMethod() == methodModel;
        boolean inSetterMethod = fieldModel.getSetterMethod() == methodModel;
        boolean isWriteExpression = HaxeExpressionUtil.isInWriteOperation(expression);
        boolean isReadExpression = HaxeExpressionUtil.isInReadOperation(expression);
        if((inGetterMethod && isReadExpression) || (inSetterMethod && isWriteExpression)) {
          reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.property.not.real.variable.cannot.access"))
                  .range(expression)
                  .withFix(addIsVarFix(fieldModel))
                  .create();
        }
      }
    }
  }

  private static HaxeFixer makeSetterNullFix(HaxeFieldModel field, HaxeDocumentModel document) {
    return new HaxeFixer(HaxeBundle.message("haxe.quickfix.make.setter.null")) {
      @Override
      public void run() {
        document.replaceElementText(field.getSetterPsi(), "null");
      }
    };
  }

  private static HaxeFixer addIsVarFix(HaxeFieldModel field) {
    return new HaxeFixer(HaxeBundle.message("haxe.quickfix.add.isvar.meta")) {
      @Override
      public void run() {
        field.getModifiers().addModifier(IS_VAR_META);
      }
    };
  }

  private static HaxeFixer removeInitFix(HaxeDocumentModel document, HaxeVarInit initializerPsi) {
    return new HaxeFixer(HaxeBundle.message("haxe.quickfix.remove.init")) {
      @Override
      public void run() {
        document.replaceElementText(initializerPsi, "", StripSpaces.BEFORE);
      }
    };
  }

}
