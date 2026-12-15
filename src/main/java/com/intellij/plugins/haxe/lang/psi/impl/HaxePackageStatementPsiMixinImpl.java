/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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

import consulo.language.ast.ASTNode;
import com.intellij.plugins.haxe.lang.psi.HaxePackageStatementPsiMixin;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxePackageStub;
import consulo.haxe.java.psi.PsiJavaCodeReferenceElement;
import consulo.haxe.java.psi.PsiModifierList;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;

/**
 * Created by srikanthg on 10/6/14.
 */
abstract public class HaxePackageStatementPsiMixinImpl extends HaxeStubBasedPsiElementBase<HaxePackageStub>
  implements HaxePackageStatementPsiMixin {

  public HaxePackageStatementPsiMixinImpl(ASTNode node) {
    super(node);
  }

  public HaxePackageStatementPsiMixinImpl(HaxePackageStub stub, IElementType nodeType) {
    super(stub, nodeType);
  }

  @Override
  public PsiJavaCodeReferenceElement getPackageReference() {
    return findChildByClass(HaxeReferenceExpression.class);
  }

  @Override
  public String getPackageName() {
    HaxePackageStub stub = getGreenStub();
    if (stub != null) {
      String name = stub.getPackageName();
      return name != null ? name : "";
    }
    HaxeReferenceExpression ref = findChildByClass(HaxeReferenceExpression.class);
    if (null != ref) {
      return ref.getQualifiedName();
    }
    return "";
  }

  @Override
  public PsiModifierList getAnnotationList() {
    // The Haxe BNF we're using doesn't allow for any annotations on package statements.
    return null;
  }
}
