/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2018 Ilya Malanin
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
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeClassStub;
import com.intellij.plugins.haxe.model.HaxeAnonymousTypeModel;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.model.type.SpecificHaxeClassReference;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiIdentifier;
import com.intellij.psi.impl.PsiClassImplUtil;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author: Fedor.Korotkov
 */
public abstract class AnonymousHaxeTypeImpl extends AbstractHaxePsiClass implements HaxeAnonymousType {
  public AnonymousHaxeTypeImpl(ASTNode node) {
    super(node);
  }

  public AnonymousHaxeTypeImpl(HaxeClassStub stub, IElementType nodeType) {
    super(stub, nodeType);
  }

  @Override
  public List<HaxeType> getHaxeExtendsList() {
    HaxeAnonymousTypeModel model = (HaxeAnonymousTypeModel) getModel();
    return model.getExtensionTypesPsi();
  }

  @Override
  public PsiClass[] getSupers() {
    HaxeAnonymousTypeModel model = (HaxeAnonymousTypeModel) getModel();
    return model.getExtendsTypes().stream()
      .map(ResultHolder::getClassType)
      .filter(Objects::nonNull)
      .map(SpecificHaxeClassReference::getHaxeClass)
      .filter(Objects::nonNull)
      .toArray(PsiClass[]::new);
  }

  @Override
  public HaxeComponentName getComponentName() {
    return null;
  }

  @Override
  public HaxeGenericParam getGenericParam() {
    // anonymous types can have generics, but they are defined in parent
    // ex. typedef Iterator<T> = {function next():T;}
    if (getParent() instanceof HaxeTypeOrAnonymous typeOrAnonymous) {
      if( typeOrAnonymous.getParent() instanceof  HaxeTypedefDeclaration typedef) {
        return typedef.getGenericParam();
      }
    }
    return null;
  }

  @Nullable
  @Override
  public PsiIdentifier getNameIdentifier() {
    // NOTE:
    // Avoid dummy nodes (ex. HaxeDummyASTNode) here, it causes problems when PSI tree is changed
    // if a name/identifier is needed try solving it in a model class instead.
    return null;
  }

  @Override
  public boolean isAnonymousType() {
    return true;
  }

}
