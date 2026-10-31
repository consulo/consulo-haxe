package com.intellij.plugins.haxe.ide.inspections.duplicates;

import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import consulo.language.psi.PsiElementVisitor;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import consulo.language.editor.annotation.HighlightSeverity;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.*;
import consulo.language.psi.PsiElement;
import java.util.HashMap;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/** The same parameter name used twice in one signature. */
@ExtensionImpl
public class HaxeParameterNameDuplicatedInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeParameterNameDuplicated";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.parameter.name.duplicated.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.validity.issues");
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }


  public static final String DEFAULT_ARG_NAME = "_";

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return checkVisitor(holder, HaxeMethod.class, HaxeParameterNameDuplicatedInspection::checkDuplicatedParameterNames);
  }

  public static void checkDuplicatedParameterNames(final HaxeMethod methodPsi, final HaxeProblemReporter reporter) {
    HashMap<String, PsiElement> argumentNames = new HashMap<String, PsiElement>();
    for (final HaxeParameterModel param : methodPsi.getModel().getParameters()) {
      String paramName = param.getName();
      if (argumentNames.containsKey(paramName) && !paramName.equals(DEFAULT_ARG_NAME)) {
        String warningMessage = HaxeBundle.message("haxe.semantic.repeated.argument.name", paramName);
        reporter.problem(HighlightSeverity.WARNING, warningMessage).range(param.getNamePsi()).create();
        reporter.problem(HighlightSeverity.WARNING, warningMessage).range(argumentNames.get(paramName)).create();
      }
      else {
        argumentNames.put(paramName, param.getNamePsi());
      }
    }
  }

}
