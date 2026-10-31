package com.intellij.plugins.haxe.lang.psi;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.psi.impl.HaxePsiCompositeElementImpl;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.List;

public abstract class HaxeEnumBodyMixinImpl extends HaxePsiCompositeElementImpl {
  public HaxeEnumBodyMixinImpl(ASTNode node) {
    super(node);
  }

  public List<HaxeEnumValueDeclaration> getEnumValueDeclarationList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, HaxeEnumValueDeclaration.class);
  }
}
