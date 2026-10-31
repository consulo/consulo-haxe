package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import consulo.application.ApplicationManager;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.impl.helper.HaxeProcessDeclarationsHelper;
import com.intellij.plugins.haxe.metadata.HaxeMetadataList;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataListOwner;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTypeName;
import com.intellij.plugins.haxe.metadata.util.HaxeMetadataUtils;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.resolve.ResolveState;
import consulo.language.impl.ast.CompositeElement;
import consulo.language.psi.resolve.PsiScopeProcessor;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiUtilCore;
import consulo.language.impl.psi.stub.StubBasedPsiElementBase;
import org.jspecify.annotations.Nullable;

import java.util.*;
import consulo.haxe.java.psi.PsiModifier;

/**
 * Stub-aware base class mirroring functionality from HaxePsiCompositeElementImpl.
 * Used as the base for all stub-aware mixin classes.
 */
public abstract class HaxeStubBasedPsiElementBase<T extends StubElement> extends StubBasedPsiElementBase<T>
  implements HaxePsiCompositeElement, HaxeModifierListOwner, HaxeMetadataListOwner {

  public HaxeStubBasedPsiElementBase(ASTNode node) {
    super(node);
  }

  public HaxeStubBasedPsiElementBase(T stub, IElementType nodeType) {
    super(stub, (IStubElementType) nodeType);
  }

  public IElementType getTokenType() {
    return getNode().getElementType();
  }


  public IElementType getIElementType() {
    return getElementTypeImpl();
  }

  @Override
  public String toString() {
    return getElementTypeImpl().toString();

  }

  @Override
  public boolean processDeclarations(PsiScopeProcessor processor,
                                     ResolveState state,
                                     PsiElement lastParent,
                                     PsiElement place) {
    return HaxeProcessDeclarationsHelper.processDeclarations(this, processor, state, lastParent, place);
  }

  // HaxeModifierListOwner implementations

  @Override
  public boolean hasModifierProperty(@PsiModifier.ModifierConstant String name) {
    HaxeModifierList list = getModifierList();
    return null != list && list.hasModifierProperty(name);
  }

  @Nullable
  @Override
  public HaxeModifierList getModifierList() {
    // This list is built in sub-classes, null is an expected value and
    // the sub-class will create a new HaxeModifierList if null is recieved.
    return null;
  }

  // HaxeMetadataListOwner implementations

  @Nullable
  @Override
  public HaxeMetadataList getMetadataList(@Nullable Class<? extends HaxeMeta> metadataType) {
    return HaxeMetadataUtils.getMetadataList(this, metadataType);
  }

  @Override
  public boolean hasMetadata(HaxeMetadataTypeName name, @Nullable Class<? extends HaxeMeta> metadataType) {
    return HaxeMetadataUtils.hasMeta(this, metadataType, name);
  }

  @Override
  public PsiElement [] getChildren() {
    PsiElement psiChild = getFirstChild();
    if (psiChild == null) return PsiElement.EMPTY_ARRAY;

    List<PsiElement> result = null;
    while (psiChild != null) {
      if (psiChild.getNode() instanceof CompositeElement || psiChild.getNode() instanceof PsiComment) {
        if (result == null) {
          result = new ArrayList<>();
        }
        result.add(psiChild);
      }
      psiChild = psiChild.getNextSibling();
    }
    return result == null ? PsiElement.EMPTY_ARRAY : PsiUtilCore.toPsiElementArray(result);
  }
}

