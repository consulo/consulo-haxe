/*
 * Copyright 2017-2017 Ilya Malanin
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.lang.psi.impl;

import com.intellij.plugins.haxe.lang.psi.HaxeImportStatement;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeStatementPsiMixin;
import com.intellij.plugins.haxe.lang.psi.HaxeVisitor;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeImportStub;
import com.intellij.plugins.haxe.model.HaxeImportModel;
import consulo.application.ReadAction;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElementVisitor;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public abstract class HaxeImportStatementPsiMixinImpl extends HaxeStubBasedPsiElementBase<HaxeImportStub>
  implements HaxeImportStatement, HaxeStatementPsiMixin {

  private HaxeImportModel myImportModel = null;

  public HaxeImportStatementPsiMixinImpl(ASTNode node) {
    super(node);
  }

  public HaxeImportStatementPsiMixinImpl(HaxeImportStub stub, IElementType nodeType) {
    super(stub, nodeType);
  }

  @Override
  public HaxeImportModel getModel() {
    if (myImportModel == null || !myImportModel.isValid()) {
      myImportModel = new HaxeImportModel(this);
    }
    return myImportModel;
  }

  public void accept(PsiElementVisitor visitor) {
    if (visitor instanceof HaxeVisitor) {
      ((HaxeVisitor)visitor).visitImportStatement(this);
    } else {
      super.accept(visitor);
    }
  }

  @Override
  public boolean equals(@Nullable Object obj) {
    if (obj == null) return false;
    if (obj == this) return true;
    if (!(obj instanceof HaxeImportStatement that)) return false;

    final HaxeReferenceExpression reference = getReferenceExpression();
    final HaxeReferenceExpression otherReference = that.getReferenceExpression();

    if (reference == null || otherReference == null) return false;
    if (!Objects.equals(reference.getText(), otherReference.getText())) return false;

    final boolean hasWildCard = getWildcard() != null;
    final boolean otherHasWildCard = that.getWildcard() != null;

    if (hasWildCard != otherHasWildCard) return false;

    final boolean hasAlias = getAlias() != null;
    final boolean otherHasAlias = that.getAlias() != null;

    if (hasAlias != otherHasAlias) return false;

    final String aliasText = hasAlias ? getAlias().getText() : null;
    final String otherAliasText = otherHasAlias ? that.getAlias().getText() : null;

    return Objects.equals(aliasText, otherAliasText);
  }

  @Override
  public int hashCode() {
    return Objects.hash(ReadAction.compute(this::getText));
  }
}
