package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeGenericParam;
import com.intellij.plugins.haxe.lang.psi.HaxeObjectLiteral;
import org.jspecify.annotations.Nullable;

public abstract class HaxeObjectLiteralTypeImpl extends AbstractHaxePsiClass {

  public HaxeObjectLiteralTypeImpl(HaxeObjectLiteral objectLiteral) {
    super(objectLiteral.getNode());
  }

  public HaxeObjectLiteralTypeImpl(ASTNode node) {
    super(node);
  }

  @Override
  public @Nullable HaxeComponentName getComponentName() {
    return null;
  }

  @Override
  public @Nullable HaxeGenericParam getGenericParam() {
    return null;
  }
}
