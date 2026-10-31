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
import consulo.navigation.ItemPresentation;
import consulo.navigation.NavigationItem;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeComponentNameStub;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.PsiElement;
import consulo.language.psi.scope.LocalSearchScope;
import consulo.content.scope.SearchScope;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.ui.image.Image;
import consulo.language.icon.IconDescriptorUpdaters;

/**
 * @author: Fedor.Korotkov
 */
@CustomLog
public abstract class HaxeNamedElementImpl extends HaxeStubBasedPsiElementBase<HaxeComponentNameStub> implements HaxeComponentName {

  public HaxeNamedElementImpl(ASTNode node) {
    super(node);
  }

  public HaxeNamedElementImpl(HaxeComponentNameStub stub, IElementType stubType) {
    super(stub, stubType);
  }

  @Override
  public PsiElement setName(String newElementName) throws IncorrectOperationException {
    final HaxeIdentifier identifier = getIdentifier();
    final HaxeIdentifier identifierNew = HaxeElementGenerator.createIdentifierFromText(getProject(), newElementName);

    final String oldName = getName();
    if (identifierNew != null) {
      getNode().replaceChild(identifier.getNode(), identifierNew.getNode());
    }

    if (oldName != null &&
        getParent() instanceof HaxeClass &&
        getParent().getParent() instanceof HaxeFile)
    {
      final HaxeFile haxeFile = (HaxeFile)getParent().getParent();
      if (oldName.equals(FileUtil.getNameWithoutExtension(haxeFile.getName()))) {
        haxeFile.setName(newElementName + "." + FileUtil.getExtension(haxeFile.getName()));
      }
    }
    return this;
  }

  @Override
  public String getName() {
    HaxeComponentNameStub stub = getStub();
    if (stub != null) {
      return stub.getName();
    }
    try {
      return getIdentifier().getText();
    }
    catch(NullPointerException npe) {
      if (log.isDebugEnabled()) log.debug(npe.getMessage());
      log.debug("Coercing to empty string");
    }
    return "";
  }

  @Override
  public PsiElement getNameIdentifier() {
    return this;
  }

  /**
   * Declarations visible only inside their block (locals, parameters, local
   * functions) get a local scope. The owning component reports the same
   * scope, so the target of a reference and the name being renamed agree.
   */
  @Override
  public SearchScope getUseScope() {
    final HaxeComponentType type = HaxeComponentType.typeOf(getParent());
    final HaxeComponent component = PsiTreeUtil.getParentOfType(getParent(), HaxeComponent.class, true);
    if (type == null || component == null) {
      return super.getUseScope();
    }
    if (type == HaxeComponentType.FUNCTION || type == HaxeComponentType.PARAMETER || type == HaxeComponentType.VARIABLE) {
      return new LocalSearchScope(component.getParent());
    }
    return super.getUseScope();
  }

  @Nullable
  public ItemPresentation getPresentation() {
    if (getParent() instanceof NavigationItem) {
      return ((NavigationItem)getParent()).getPresentation();
    }
    return null;
  }

  public Image getIcon(int flags) {
    return IconDescriptorUpdaters.getIcon(getParent(), flags);
  }
}
