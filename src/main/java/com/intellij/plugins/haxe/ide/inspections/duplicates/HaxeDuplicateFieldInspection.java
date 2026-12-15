package com.intellij.plugins.haxe.ide.inspections.duplicates;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import consulo.language.psi.PsiElementVisitor;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import consulo.language.editor.annotation.HighlightSeverity;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.*;
import java.util.*;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import com.intellij.plugins.haxe.ide.inspections.hierarchy.HaxeClassInspectionUtil;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/** Members declared more than once in one class. */
@ExtensionImpl
public class HaxeDuplicateFieldInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeDuplicateField";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.duplicated.field.name");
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
    return checkVisitor(holder, HaxeClass.class, HaxeDuplicateFieldInspection::checkDuplicateFields);
  }
  public static void checkDuplicateFields(final HaxeClass clazzPsi, final HaxeProblemReporter reporter) {
    HaxeClassModel clazz = HaxeClassInspectionUtil.modelToCheck(clazzPsi);
    if (clazz != null) checkDuplicatedFields(clazz, reporter);
  }
  static private void checkDuplicatedFields(final HaxeClassModel clazz, final HaxeProblemReporter reporter) {

    Map<String, HaxeBaseMemberModel> map = new HashMap<>();
    Set<HaxeBaseMemberModel> repeatedMembers = new HashSet<>();
    for (HaxeBaseMemberModel member : clazz.getMembersSelf()) {
      final String memberName = member.getName();
      HaxeBaseMemberModel repeatedMember = map.get(memberName);
      if (repeatedMember instanceof  HaxeMemberModel memberModel) {
        if (!memberModel.isOverload()) {
          repeatedMembers.add(member);
          repeatedMembers.add(repeatedMember);
        }
      }
      else {
        map.put(memberName, member);
      }
    }

    for (HaxeBaseMemberModel member : repeatedMembers) {
      reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.duplicate.class.field.declaration", member.getName()))
        .range(member.getNameOrBasePsi())
        .create();
    }
  }

}
