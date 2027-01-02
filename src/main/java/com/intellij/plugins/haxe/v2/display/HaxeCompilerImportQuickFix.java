package com.intellij.plugins.haxe.v2.display;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeImportStatement;
import com.intellij.plugins.haxe.util.HaxeAddImportHelper;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;

import java.util.regex.Pattern;

/**
 * Imports the type the compiler suggested for an unresolved identifier,
 * through {@link HaxeAddImportHelper}, the plugin's single place for adding
 * imports. Implements both fix interfaces, because Inspect Code keeps an
 * annotation's fix only when it is a {@link LocalQuickFix}.
 */
final class HaxeCompilerImportQuickFix implements LocalQuickFix {
  private final String qualifiedName;

  HaxeCompilerImportQuickFix(String qualifiedName) {
    this.qualifiedName = qualifiedName;
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.diagnostics.fix.import", qualifiedName);
  }


  public String getFamilyName() {
    return HaxeBundle.message("haxe.diagnostics.fix.family");
  }

  @Override
  public boolean isAvailable(ProblemDescriptor descriptor) {
    PsiFile file = descriptor.getFile();
    return file instanceof HaxeFile && !alreadyImported(file);
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiFile file = descriptor.getFile();
    HaxeAddImportHelper.addImport(qualifiedName, file);
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }

  private boolean alreadyImported(PsiFile file) {
    // the whole statement `import <qualified name>;` with any whitespace around the path
    Pattern statement = Pattern.compile("import\\s+" + Pattern.quote(qualifiedName) + "\\s*;");
    return PsiTreeUtil.findChildrenOfType(file, HaxeImportStatement.class).stream()
      .anyMatch(existing -> statement.matcher(existing.getText()).matches());
  }
}
