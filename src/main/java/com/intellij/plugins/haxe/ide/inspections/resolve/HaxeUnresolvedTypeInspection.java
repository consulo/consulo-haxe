package com.intellij.plugins.haxe.ide.inspections.resolve;

import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.actions.HaxeStaticMemberAddImportIntentionAction;
import com.intellij.plugins.haxe.ide.actions.HaxeTypeAddImportIntentionAction;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.indexes.unified.*;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataCompileTimeMeta;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTypeName;
import com.intellij.plugins.haxe.model.HaxeBaseMemberModel;
import com.intellij.plugins.haxe.model.HaxeMemberModel;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.ArrayList;
import java.util.List;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * Type or reference names that do not resolve but DO match a known class or
 * public static member elsewhere in the project — the add-import cases.
 * As an inspection its findings carry a profile toggle/severity and land
 * under the Haxe group in batch runs;
 * expression-level unresolved references are {@link HaxeUnresolvedSymbolInspection}.
 */
@ExtensionImpl
public class HaxeUnresolvedTypeInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeUnresolvedType";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.unresolved.type.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.probable.bugs");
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
    List<TextRange> reportedRanges = new ArrayList<>();
    return new PsiElementVisitor() {
      @Override
      public void visitElement(PsiElement element) {
        if (AnnotatorUtil.shouldSkip(element)) return;

        if (element instanceof HaxeType type) {
          HaxeReferenceExpression expression = type.getReferenceExpression();
          if (expression.resolve() == null) {
            report(expression, reporter, reportedRanges);
          }
        }
        else if (element instanceof HaxeReferenceExpression expression) {
          if (expression.resolve() == null) {
            report(expression, reporter, reportedRanges);
          }
        }
      }
    };
  }

  private static void report(HaxeReferenceExpression expression, HaxeProblemReporter reporter,
                             List<TextRange> reportedRanges) {
    final GlobalSearchScope scope = HaxeResolveUtil.getScopeForElement(expression);
    List<HaxeMemberModel> members = new ArrayList<>();
    List<HaxeComponent> classes = new ArrayList<>(HaxeClassNameUnifiedIndex.getByNameFiltered(expression.getText(), expression.getProject(), scope));
    if (expression.getParent() instanceof HaxeCallExpression) {
      members.addAll(findStaticMembers(expression.getText(), expression.getProject(), scope, true, false));
    } else {
      members.addAll(findStaticMembers(expression.getText(), expression.getProject(), scope, false, true));
    }

    boolean classesFound = !classes.isEmpty();
    boolean membersFound = !members.isEmpty();

    if (classesFound || membersFound) {
      // operator overload metas have no "real" references - the check is skipped
      if (isCompileTimeMeta(expression, HaxeMeta.OP)) return;
      // a HaxeType's reference expression is visited both as the type's child
      // and as a reference in its own right - report the span once
      TextRange textRange = expression.getTextRange();
      if (reportedRanges.contains(textRange)) return;
      reportedRanges.add(textRange);

      HaxeProblemReporter.Problem problem =
        reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.unresolved.type")).range(expression);
      if (classesFound) {
        problem.withFix(new HaxeTypeAddImportIntentionAction(expression, classes));
      }
      if (membersFound) {
        problem.withFix(new HaxeStaticMemberAddImportIntentionAction(expression, members));
      }
      problem.create();
    }
  }

  private static boolean isCompileTimeMeta(HaxeReferenceExpression expression, HaxeMetadataTypeName metadataTypeName) {
    HaxeMetadataCompileTimeMeta type = PsiTreeUtil.getParentOfType(expression, HaxeMetadataCompileTimeMeta.class);
    return type != null && type.isType(metadataTypeName);
  }

  private static List<HaxeMemberModel> findStaticMembers(String memberName,
                                                         Project project,
                                                         GlobalSearchScope scope,
                                                         boolean includeMethods,
                                                         boolean includeFields) {
    List<HaxeMemberModel> results = new ArrayList<>();
    if (includeMethods) {
      for (HaxeMethod method : HaxeStaticMethodNameUnifiedIndex.getByName(memberName, project, scope)) {
        if (method.isPublic()) {
          results.add(method.getModel());
        }
      }
    }
    if (includeFields) {
      for (HaxePsiField field : HaxeStaticFieldNameUnifiedIndex.getByName(memberName, project, scope)) {
        if (field.isPublic()) {
          HaxeBaseMemberModel base = field.getModel();
          if (base instanceof HaxeMemberModel memberModel) {
            results.add(memberModel);
          }
        }
      }
    }
    return results;
  }
}
