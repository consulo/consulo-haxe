package com.intellij.plugins.haxe.ide.inspections.style;

import consulo.language.editor.inspection.ProblemsHolder;
import com.intellij.plugins.haxe.lang.psi.HaxePackageStatement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.document.Document;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.annotator.HaxeProblemReporter;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.model.fixer.HaxeFixer;
import com.intellij.plugins.haxe.util.PsiFileUtils;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFileSystemItem;
import org.apache.commons.lang3.StringUtils;
import java.util.List;
import com.intellij.plugins.haxe.ide.inspections.HaxeInspection;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/** Package naming conventions: lower-case parts, name matching the directory. */
@ExtensionImpl
public class HaxePackageNameInspection extends HaxeInspection {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxePackageName";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.package.name.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.naming.conventions");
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
    return checkVisitor(holder, HaxePackageStatement.class, HaxePackageNameInspection::check);
  }


  public static void check(HaxePackageStatement element, HaxeProblemReporter reporter) {
    HaxeFile file = (HaxeFile)element.getContainingFile();
    if (element != file.getPackageStatement()) return; // the annotator flags the extras

    final HaxeReferenceExpression expression = element.getReferenceExpression();
    String packageName = (expression != null) ? expression.getText() : "";
    PsiDirectory fileDirectory = file.getParent();
    if (fileDirectory == null) return;
    List<PsiFileSystemItem> fileRange = PsiFileUtils.getRange(PsiFileUtils.findRoot(fileDirectory), fileDirectory);
    fileRange.remove(0);
    String actualPath = PsiFileUtils.getListPath(fileRange);
    final String actualPackage = actualPath.replace('/', '.');

    for (String packagePart : StringUtils.split(packageName, '.')) {
      if (!packagePart.substring(0, 1).toLowerCase().equals(packagePart.substring(0, 1))) {
        String errorMessage = HaxeBundle.message("haxe.semantic.package.name.must.start.with.lower.case", packagePart);
        reporter.problem(HighlightSeverity.ERROR, errorMessage).range(element).create();
      }
    }

    if (!packageName.equals(actualPackage)) {
      reporter.problem(HighlightSeverity.ERROR, HaxeBundle.message("haxe.semantic.invalid.package.name", packageName, actualPackage))
        .range(element)
        .withFix(
          new HaxeFixer(HaxeBundle.message("haxe.quickfix.fix.package")) {
            @Override
            public void run() {
              Document document =
                PsiDocumentManager.getInstance(element.getProject()).getDocument(element.getContainingFile());

              if (expression != null) {
                TextRange range = expression.getTextRange();
                document.replaceString(range.getStartOffset(), range.getEndOffset(), actualPackage);
              }
              else {
                int offset =
                  element.getNode().findChildByType(HaxeTokenTypes.OSEMI).getTextRange().getStartOffset();
                document.replaceString(offset, offset, actualPackage);
              }
            }
          }
        )
        .create();
    }
  }

}
