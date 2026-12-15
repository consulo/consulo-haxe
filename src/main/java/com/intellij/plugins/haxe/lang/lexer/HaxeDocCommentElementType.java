package com.intellij.plugins.haxe.lang.lexer;

import consulo.language.ast.ASTNode;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiBuilderFactory;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.parser.HaxePsiDocCommentImpl;
import consulo.language.psi.PsiElement;
import consulo.language.ast.ILazyParseableElementType;

/**
 * The doc comment chameleon: the flex lexer still emits one token, and the
 * line-oriented sub-tree ({@link HaxeDocTokenTypes}) is parsed on demand from
 * {@link HaxeDocLexer} - consumers that never look inside pay nothing.
 */
public class HaxeDocCommentElementType extends ILazyParseableElementType {

  public HaxeDocCommentElementType() {
    super("DOC_COMMENT", HaxeLanguage.INSTANCE);
  }

  @Override
  public ASTNode createNode(CharSequence text) {
    return new HaxePsiDocCommentImpl(this, text);
  }

  @Override
  protected ASTNode doParseContents(ASTNode chameleon, PsiElement psi) {
    Project project = psi.getProject();
    PsiBuilder builder = PsiBuilderFactory.getInstance()
      .createBuilder(project, chameleon, new HaxeDocLexer(), getLanguage(), chameleon.getChars());
    PsiBuilder.Marker root = builder.mark();
    while (!builder.eof()) {
      builder.advanceLexer();
    }
    root.done(this);
    return builder.getTreeBuilt().getFirstChildNode();
  }
}
