/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2018-2020 Eric Bishton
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
import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.NavigateOptions;
import consulo.language.ast.ASTNode;
import consulo.language.Language;
import consulo.navigation.ItemPresentation;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeType;
import com.intellij.plugins.haxe.lang.psi.HaxeTypeParam;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeEmptyContainerStub;
import com.intellij.plugins.haxe.metadata.HaxeMetadataList;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTypeName;
import com.intellij.plugins.haxe.metadata.util.HaxeMetadataUtils;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiInvalidElementAccessException;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiReference;
import consulo.language.psi.resolve.ResolveState;
import consulo.language.psi.resolve.PsiScopeProcessor;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.content.scope.SearchScope;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiUtilCore;
import consulo.util.collection.ArrayFactory;
import consulo.language.util.IncorrectOperationException;
import lombok.CustomLog;

import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.haxe.java.psi.PsiAnnotation;
import consulo.haxe.java.psi.PsiArrayType;
import consulo.haxe.java.psi.PsiType;
import consulo.haxe.java.psi.PsiTypeVisitor;
import consulo.ui.image.Image;
import consulo.language.icon.IconDescriptorUpdaters;
import consulo.language.version.LanguageVersion;

/**
 * A class to encapsulate/override PsiType so that its interface can be used with Haxe.
 *
 * This class is used to get around the fact that PsiType isn't an interface.
 * Instead, we re-implement everything and introduce a has-a relationship
 * to the erstwhile child class.
 *
 * Created by ebishton on 10/18/14.
 */
@CustomLog
public class HaxePsiTypeAdapter extends PsiType implements HaxeType {

  static {
  }
  public static final HaxePsiPrimitiveType DYNAMIC = new HaxePsiPrimitiveType("Dynamic", PsiAnnotation.EMPTY_ARRAY);

  HaxeType myType = null;

  public HaxePsiTypeAdapter(HaxeType haxeType) {
    // Haxe doesn't use annotations in the same way that Java does.  Instead, they're all
    // modifiers, including macros (which are more like annotations).
    super(PsiAnnotation.EMPTY_ARRAY);
    myType = haxeType;
  }


  //
  // ParameterListOwner methods.
  //
  //
  //@Override
  //public boolean hasTypeParameters() {
  //  return myType.hasTypeParameters();
  //}
  //
  //@Nullable
  //@Override
  //public PsiTypeParameterList getTypeParameterList() {
  //  return myType.getTypeParameterList();
  //}
  //
  ////@Override
  //public PsiTypeParameter[] getTypeParameters() {
  //  return myType.getTypeParameters();
  //}

  //
  // PsiMember methods.
  //
  //
  //@Nullable
  //@Override
  //public PsiClass getContainingClass() {
  //  return myType.getContainingClass();
  //}
  //
  ////
  //// PsiModifierListOwner methods.
  ////
  //
  //@Nullable
  //@Override
  //public PsiModifierList getModifierList() {
  //  return myType.getModifierList();
  //}
  //
  //@Override
  //public boolean hasModifierProperty(@PsiModifier.ModifierConstant String name) {
  //  return myType.hasModifierProperty(name);
  //}

  //
  // HaxeMetadataListOwner
  //

  @Override
  public HaxeMetadataList getMetadataList(@Nullable Class<? extends HaxeMeta> metadataType) {
    return HaxeMetadataUtils.getMetadataList(this, metadataType);
  }

  @Override
  public boolean hasMetadata(HaxeMetadataTypeName name, @Nullable Class<? extends HaxeMeta> metadataType) {
    return HaxeMetadataUtils.hasMeta(this, metadataType, name);
  }

  //
  // PsiType methods.
  //

  public static final HaxePsiTypeAdapter[] EMPTY_ARRAY = new HaxePsiTypeAdapter[0];
  public static final ArrayFactory<HaxePsiTypeAdapter> ARRAY_FACTORY = new ArrayFactory<HaxePsiTypeAdapter>() {
    @Override
    public HaxePsiTypeAdapter[] create(int count) {
      return count == 0 ? EMPTY_ARRAY : new HaxePsiTypeAdapter[count];
    }
  };

  public static HaxePsiTypeAdapter[] createArray(int count) {
    return ARRAY_FACTORY.create(count);
  }


  @Override
  public PsiArrayType createArrayType() {
    // Wrong answer, but until we need it, we can punt.
    // TODO: Implement HaxePsiAdapter.createArrayType
    log.debug("Implement HaxePsiAdapter.createArrayType");
    return new PsiArrayType(this);
  }

  @Override
  public String getPresentableText() {
    return myType.getText();
  }

  @Override
  public String getCanonicalText(boolean annotated) {
    return getCanonicalText();
  }

  @Override
  public String getCanonicalText() {
    return myType.getText();
  }

  @Override
  public String getInternalCanonicalText() {
    return myType.getText();
  }

  @Override
  public boolean isValid() {
    return myType.isValid();
  }

  @Override
  public boolean isAssignableFrom(PsiType type) {
    // Java uses the TypeConversionUtil.canAssignToFrom, which will most likely fail.
    // TODO: Implement HaxePsiAdapter.isAssignableFrom
    log.debug("Implement HaxePsiAdapter.isAssignableFrom()");
    return super.isAssignableFrom(type);
  }

  @Override
  public boolean isConvertibleFrom(PsiType type) {
    // Java uses the TypeConversionUtil.isConvertable, which will most likely fail.
    // TODO: Implement HaxePsiAdapter.isConvertibleFrom
    log.debug("Implement HaxePsiAdapter.isConvertibleFrom()");
    return super.isConvertibleFrom(type);
  }

  @Override
  public boolean equalsToText(String text) {
    return text.equals(myType.getText());
  }

  @Override
  public void accept(PsiElementVisitor visitor) {
    myType.accept(visitor);
  }


  @Nullable
  @Override
  public GlobalSearchScope getResolveScope() {
    return myType.getResolveScope();
  }

  @Override
  public PsiType[] getSuperTypes() {
    // TODO: Verify that we don't need to find supertypes through HaxePsiTypeAdapter.getSuperTypes().
    // XXX: This seems like a likely code path for call hierarchies.
    return EMPTY_ARRAY;
  }

  @Override
  public PsiAnnotation[] getAnnotations() {
    // TODO: ?? Find and convert modifiers to annotations for HaxePsiTypeAdapter.getAnnotations() ??
    return PsiAnnotation.EMPTY_ARRAY;
  }

  @Override
  public PsiAnnotation findAnnotation(String qualifiedName) {
    // TODO: ?? Find and convert modifiers to annotations for HaxePsiTypeAdapter.findAnnotation() ??
    return super.findAnnotation(qualifiedName);
  }

  @Override
  public PsiAnnotation addAnnotation(String qualifiedName) {
    // Duplicate the super's behavior.
    throw new UnsupportedOperationException();
  }

  @Override
  public PsiAnnotation[] getApplicableAnnotations() {
    return PsiAnnotation.EMPTY_ARRAY;
  }

  @Override
  public String toString() {
    return "HaxePsiTypeAdapter:" + getPresentableText();
  }

  @Override
  public <A> A accept(PsiTypeVisitor<A> visitor) {
    // TODO: Figure out what accept is supposed to do for HaxePsiTypeAdapter.
    log.debug("Unimplemented HaxePsiTypeAdapter.accept(PsiTypeVisitor<A>) was called.");
    return null; // visitor.visitPsiType(this); // Hmm, ain't no such thing.
  }

  //
  // HaxeType methods.
  //

  @Nullable
  @Override
  public HaxeEmptyContainerStub getStub() {
    return myType.getStub();
  }

  @Override
  public IStubElementType getElementType() {
    return myType.getElementType();
  }

  @Override
  public HaxeReferenceExpression getReferenceExpression() {
    return myType.getReferenceExpression();
  }

  @Nullable
  @Override
  public HaxeTypeParam getTypeParam() {
    return myType.getTypeParam();
  }

  @Nullable
  @Override
  public PsiType getPsiType() {
    return this;
  }

  @Override
  public IElementType getTokenType() {
    return myType.getTokenType();
  }

  @Nullable
  @Override
  public String getName() {
    return myType.getName();
  }

  @Nullable
  @Override
  public ItemPresentation getPresentation() {
    return myType.getPresentation();
  }

  @Override
  public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
    return myType.navigateAsync();
  }

  @RequiredReadAction
  @Override
  public NavigateOptions calcNavigateOptions() {
    return myType.calcNavigateOptions();
  }

  @Override
  public Project getProject() throws PsiInvalidElementAccessException {
    return myType.getProject();
  }

  // Consulo: PsiElement#getLanguageVersion
  @Override
  public LanguageVersion getLanguageVersion() {
    return myType.getLanguageVersion();
  }

  @Override
  public Language getLanguage() {
    return myType.getLanguage();
  }

  @Override
  public PsiManager getManager() {
    return myType.getManager();
  }

  @Override
  public PsiElement[] getChildren() {
    return myType.getChildren();
  }

  @Override
  public PsiElement getParent() {
    return myType.getParent();
  }

  @Override
  public PsiElement getFirstChild() {
    return myType.getFirstChild();
  }

  @Override
  public PsiElement getLastChild() {
    return myType.getLastChild();
  }

  @Override
  public PsiElement getNextSibling() {
    return myType.getNextSibling();
  }

  @Override
  public PsiElement getPrevSibling() {
    return myType.getPrevSibling();
  }

  @Override
  public PsiFile getContainingFile() throws PsiInvalidElementAccessException {
    return myType.getContainingFile();
  }

  @Override
  public TextRange getTextRange() {
    return myType.getTextRange();
  }

  @Override
  public int getStartOffsetInParent() {
    return myType.getStartOffsetInParent();
  }

  @Override
  public int getTextLength() {
    return myType.getTextLength();
  }

  @Nullable
  @Override
  public PsiElement findElementAt(int offset) {
    return myType.findElementAt(offset);
  }

  @Nullable
  @Override
  public PsiReference findReferenceAt(int offset) {
    return myType.findReferenceAt(offset);
  }

  @Override
  public int getTextOffset() {
    return myType.getTextOffset();
  }

  @Override
  public String getText() {
    return myType.getText();
  }

  @Override
  public char[] textToCharArray() {
    return myType.textToCharArray();
  }

  @Override
  public PsiElement getNavigationElement() {
    return myType.getNavigationElement();
  }

  @Override
  public PsiElement getOriginalElement() {
    return myType.getOriginalElement();
  }

  @Override
  public boolean textMatches(CharSequence text) {
    return myType.textMatches(text);
  }

  @Override
  public boolean textMatches(PsiElement element) {
    return myType.textMatches(element);
  }

  @Override
  public boolean textContains(char c) {
    return myType.textContains(c);
  }


  @Override
  public void acceptChildren(PsiElementVisitor visitor) {
    myType.acceptChildren(visitor);
  }

  @Override
  public PsiElement copy() {
    return (HaxePsiTypeAdapter)((HaxeType)myType.copy()).getPsiType();
  }

  @Override
  public PsiElement add(PsiElement element) throws IncorrectOperationException {
    return myType.add(element);
  }

  @Override
  public PsiElement addBefore(PsiElement element, @Nullable PsiElement anchor) throws IncorrectOperationException {
    return myType.addBefore(element, anchor);
  }

  @Override
  public PsiElement addAfter(PsiElement element, @Nullable PsiElement anchor) throws IncorrectOperationException {
    return myType.addAfter(element, anchor);
  }

  @Override
  @Deprecated
  public void checkAdd(PsiElement element) throws IncorrectOperationException {
    myType.checkAdd(element);
  }

  @Override
  public PsiElement addRange(PsiElement first, PsiElement last) throws IncorrectOperationException {
    return myType.addRange(first, last);
  }

  @Override
  public PsiElement addRangeBefore(PsiElement first, PsiElement last, PsiElement anchor)
    throws IncorrectOperationException {
    return myType.addRangeBefore(first, last, anchor);
  }

  @Override
  public PsiElement addRangeAfter(PsiElement first, PsiElement last, PsiElement anchor) throws IncorrectOperationException {
    return myType.addRangeAfter(first, last, anchor);
  }

  @Override
  public void delete() throws IncorrectOperationException {
    myType.delete();
  }

  @Override
  @Deprecated
  public void checkDelete() throws IncorrectOperationException {
    myType.checkDelete();
  }

  @Override
  public void deleteChildRange(PsiElement first, PsiElement last) throws IncorrectOperationException {
    myType.deleteChildRange(first, last);
  }

  @Override
  public PsiElement replace(PsiElement newElement) throws IncorrectOperationException {
    // XXX: Might need to return a PsiType for it, if it's a HaxeType.
    return myType.replace(newElement);
  }

  @Override
  public boolean isWritable() {
    return myType.isWritable();
  }

  @Nullable
  @Override
  public PsiReference getReference() {
    return myType.getReference();
  }

  @Override
  public PsiReference[] getReferences() {
    return myType.getReferences();
  }

  @Nullable
  @Override
  public <T> T getCopyableUserData(Key<T> key) {
    return myType.getCopyableUserData(key);
  }

  @Override
  public <T> void putCopyableUserData(Key<T> key, @Nullable T value) {
    myType.putCopyableUserData(key, value);
  }

  @Override
  public boolean processDeclarations(PsiScopeProcessor processor,
                                     ResolveState state,
                                     @Nullable PsiElement lastParent,
                                     PsiElement place) {
    return myType.processDeclarations(processor, state, lastParent, place);
  }

  @Nullable
  @Override
  public PsiElement getContext() {
    return myType.getContext();
  }

  @Override
  public boolean isPhysical() {
    return myType.isPhysical();
  }

  @Override
  public SearchScope getUseScope() {
    return myType.getUseScope();
  }

  @Override
  public ASTNode getNode() {
    PsiUtilCore.ensureValid(myType);
    return myType.getNode();
  }

  @Override
  public boolean isEquivalentTo(PsiElement another) {
    return myType.isEquivalentTo(another);
  }

  public Image getIcon(int flags) {
    return IconDescriptorUpdaters.getIcon(myType, flags);
  }

  @Nullable
  @Override
  public <T> T getUserData(Key<T> key) {
    return myType.getUserData(key);
  }

  @Override
  public <T> void putUserData(Key<T> key, @Nullable T value) {
    myType.putUserData(key, value);
  }

}
