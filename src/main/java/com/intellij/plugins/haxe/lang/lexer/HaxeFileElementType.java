package com.intellij.plugins.haxe.lang.lexer;

import consulo.language.ast.ASTNode;
import com.intellij.lang.LanguageParserDefinitions;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiBuilderFactory;
import consulo.language.parser.PsiParser;
import consulo.language.lexer.Lexer;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.psi.PsiElement;
import consulo.language.ast.IFileElementType;

/**
 * The Haxe file node. Parses with a lexer whose {@code #if} evaluation
 * follows the file's own resolve context ({@link HaxeLexer#forFile}); the
 * platform's default would take the parser definition's project-wide lexer.
 */
public final class HaxeFileElementType extends IFileElementType {

  public HaxeFileElementType() {
    super("HAXEFILE", HaxeLanguage.INSTANCE);
  }

  @Override
  protected ASTNode doParseContents(ASTNode chameleon, PsiElement psi) {
    Project project = psi.getProject();
    Lexer lexer = HaxeLexer.forFile(project, psi.getContainingFile());
    PsiBuilder builder = PsiBuilderFactory.getInstance()
      .createBuilder(project, chameleon, lexer, HaxeLanguage.INSTANCE, chameleon.getChars());
    PsiParser parser = LanguageParserDefinitions.INSTANCE.forLanguage(HaxeLanguage.INSTANCE).createParser(project);
    return parser.parse(this, builder).getFirstChildNode();
  }
}
