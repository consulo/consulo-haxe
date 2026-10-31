package com.intellij.plugins.haxe.v2.display;

import consulo.language.editor.intention.IntentionAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeImportStatement;
import com.intellij.plugins.haxe.util.HaxeAddImportHelper;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;

import java.util.regex.Pattern;
import consulo.localize.LocalizeValue;

/**
 * Imports the type the compiler suggested for an unresolved identifier,
 * through {@link HaxeAddImportHelper}, the plugin's single place for adding
 * imports. Implements both fix interfaces, because Inspect Code keeps an
 * annotation's fix only when it is a {@link LocalQuickFix}.
 */
final class HaxeCompilerImportQuickFix implements IntentionAction, LocalQuickFix {
  private final String qualifiedName;

  HaxeCompilerImportQuickFix(String qualifiedName) {
    this.qualifiedName = qualifiedName;
  }

  @Override
  public LocalizeValue getText() {
    return HaxeBundle.messageValue("haxe.diagnostics.fix.import", qualifiedName);
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of(getText());
  }


  public String getFamilyName() {
    return HaxeBundle.message("haxe.diagnostics.fix.family");
  }

  @Override
  public boolean isAvailable(Project project, Editor editor, PsiFile file) {
    return file instanceof HaxeFile && !alreadyImported(file);
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
    HaxeAddImportHelper.addImport(qualifiedName, file);
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement element = descriptor.getPsiElement();
    if (element != null) {
      HaxeAddImportHelper.addImport(qualifiedName, element.getContainingFile());
    }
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
