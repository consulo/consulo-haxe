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

import consulo.annotation.access.RequiredReadAction;
import consulo.navigation.NavigateOptions;
import consulo.language.ast.ASTNode;
import consulo.language.Language;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import consulo.language.psi.PsiComment;
import consulo.haxe.java.psi.PsiDocCommentOwner;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.haxe.java.psi.PsiDocCommentImpl;
import consulo.language.impl.ast.SharedImplUtil;
import consulo.haxe.java.psi.PsiDocComment;
import consulo.haxe.java.psi.PsiDocTag;


/**
 * @author: Srikanth.Ganapavarapu
 */
public class HaxePsiDocComment extends PsiDocCommentImpl implements PsiDocComment {

  private HaxeNamedComponent mOwnerComponent;

  public HaxePsiDocComment(HaxeNamedComponent owner, PsiComment comment) {
    super(comment.getText());
    mOwnerComponent = owner;
  }

  @Override
  public PsiDocCommentOwner getOwner() {
    final PsiElement parent = mOwnerComponent;
    if (parent instanceof PsiDocCommentOwner) {
      final PsiDocCommentOwner owner = (PsiDocCommentOwner) parent;
      if (owner.getDocComment() == this) {
        return owner;
      }
    }
    // HaxeXXX component owners that are not yet adapted to PsiXXX
    return null;
  }

  @Override
  public PsiElement getParent() {
    return mOwnerComponent;
  }

  @Override
  public PsiFile getContainingFile() {
    return mOwnerComponent.getContainingFile();
  }

  @Override
  public boolean isWritable() {
    return SharedImplUtil.isWritable(mOwnerComponent.getNode());
  }

  @Override
  public Project getProject() {
    return mOwnerComponent.getProject();
  }

  @RequiredReadAction
  @Override
  public NavigateOptions calcNavigateOptions() {
    return mOwnerComponent.calcNavigateOptions();
  }

  @Override
  public Language getLanguage() {
    return mOwnerComponent.getLanguage();
  }

  @Override
  public ASTNode getNode() {
    return mOwnerComponent.getNode();
  }

  @Override
  public boolean isValid() {
    return true;
  }

  @Override
  public String toString() {
    return "HaxePsiDocComment";
  }

  // overriding to avoid issues with some JavaDoc logic
  @Override
  public PsiDocTag [] getTags() {
    return new PsiDocTag[]{};
  }

  @Override
  public PsiDocTag findTagByName(String name) {
    return null;
  }

  @Override
  public PsiDocTag [] findTagsByName(String name) {
    return new PsiDocTag[]{};
  }
}
