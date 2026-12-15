package com.intellij.plugins.haxe.ide.inspections.members;

import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import consulo.language.psi.PsiElementVisitor;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import consulo.language.editor.annotation.HighlightSeverity;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/** Extern-class and interface methods must declare parameter and return types. */
@ExtensionImpl
public class HaxeMissingTypeTagOnExternAndInterfaceInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeMissingTypeTagOnExternAndInterface";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.missing.type.tag.on.extern.or.interface.name");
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
    return checkVisitor(holder, HaxeMethod.class, HaxeMissingTypeTagOnExternAndInterfaceInspection::checkMissingTypeTags);
  }
  public static void checkMissingTypeTags(final HaxeMethod methodPsi, final HaxeProblemReporter reporter) {
    checkTypeTagInInterfacesAndExternClass(methodPsi.getModel(), reporter);
  }
  private static void checkTypeTagInInterfacesAndExternClass(final HaxeMethodModel currentMethod, final HaxeProblemReporter reporter) {
    HaxeClassModel currentClass = currentMethod.getDeclaringClass();
    if (currentClass != null) { //make sure it's not a module method
      if (currentClass.isExtern() || currentClass.isInterface()) {
        if (currentMethod.getReturnTypeTagPsi() == null && !currentMethod.isConstructor()) {
          reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.type.required"))
            .range(currentMethod.getNameOrBasePsi())
            .create();
        }
        for (final HaxeParameterModel param : currentMethod.getParameters()) {
          if (param.getTypeTagPsi() == null) {
            reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.type.required"))
              .range(param.getBasePsi())
              .create();
          }
        }
      }
    }
  }

}
