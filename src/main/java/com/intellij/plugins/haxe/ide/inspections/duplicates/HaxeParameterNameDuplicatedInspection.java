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

/** The same parameter name used twice in one signature. */
public class HaxeParameterNameDuplicatedInspection extends HaxeInspection {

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
