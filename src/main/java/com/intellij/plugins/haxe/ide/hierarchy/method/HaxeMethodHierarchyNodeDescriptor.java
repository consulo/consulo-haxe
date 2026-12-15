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
package com.intellij.plugins.haxe.ide.hierarchy.method;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyNodeDescriptor;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyUtils;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.colorScheme.TextAttributes;
import consulo.component.util.Iconable;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiMethod;
import consulo.language.editor.hierarchy.HierarchyNodeDescriptor;
import consulo.language.icon.IconDescriptorUpdaters;
import consulo.language.psi.PsiElement;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.util.CompositeAppearance;
import consulo.ui.image.Image;
import consulo.ui.image.ImageEffects;
import consulo.util.lang.Comparing;
import org.jspecify.annotations.Nullable;

import java.awt.*;

/**
 * Created by ebishton on 11/3/14.
 */
public final class HaxeMethodHierarchyNodeDescriptor extends HaxeHierarchyNodeDescriptor {

  //
  // Lifted, Lock, Stock, and Barrel from MethodHierarchyNodeDescriptor.  Then
  // hacked on for Haxe purposes.  The original MethodHierarchyNodeDescriptor,
  // while not final, had methods that were, and we needed to override them.
  //

  private @Nullable Image myRawIcon;
  private @Nullable Image myStateIcon;
  private @Nullable HaxeMethodHierarchyTreeStructure myTreeStructure;

  public HaxeMethodHierarchyNodeDescriptor(final Project project,
                                       final @Nullable HierarchyNodeDescriptor parentDescriptor,
                                       final PsiElement aClass,
                                       final boolean isBase,
                                       final @Nullable HaxeMethodHierarchyTreeStructure treeStructure
  ) {
    super(project, parentDescriptor, aClass, isBase);
    myTreeStructure = treeStructure;
  }

  public final void setTreeStructure(final HaxeMethodHierarchyTreeStructure treeStructure) {
    myTreeStructure = treeStructure;
  }

  @Nullable PsiMethod getMethod(final PsiClass aClass, final boolean checkBases) {
    return HaxeHierarchyUtils.findBaseMethodInClass(myTreeStructure.getBaseMethod(), aClass, checkBases);
  }

  /**
  * Element for OpenFileDescriptor
  */
  public final @Nullable PsiElement getTargetElement() {
    final HaxeClass theHaxeClass = getHaxeClass();
    if ((null == theHaxeClass) || (! theHaxeClass.isValid())) return null;
    final PsiMethod method = getMethod(theHaxeClass, false);
    if (method != null) return method;
    return theHaxeClass;
  }

  // Consulo: upstream's browser getElementFromDescriptor() ("essential for auto-scrolling to source")
  @Override
  public @Nullable PsiElement getHierarchyElement() {
    return getTargetElement();
  }

  @Override
  @RequiredUIAccess
  public final boolean update() {
    int flags = Iconable.ICON_FLAG_VISIBILITY;
    if (isMarkReadOnly()){
      flags |= Iconable.ICON_FLAG_READ_STATUS;
    }

    boolean changes = super.update();

    final PsiElement psiClass = getHaxeClass();

    if (psiClass == null){
      final String invalidPrefix = HaxeBundle.message("haxe.hierarchy.node.invalid.prefix");
      if (!myHighlightedText.getText().startsWith(invalidPrefix)) {
        myHighlightedText.getBeginning().addText(invalidPrefix, HierarchyNodeDescriptor.getInvalidPrefixAttributes());
      }
      return true;
    }

    final Image newRawIcon = IconDescriptorUpdaters.getIcon(psiClass, flags);
    final Image newStateIcon = psiClass instanceof PsiClass ? calculateState((PsiClass)psiClass) : PlatformIconGroup.hierarchyMethoddefined();

    if (changes || newRawIcon != myRawIcon || newStateIcon != myStateIcon) {
      changes = true;

      myRawIcon = newRawIcon;
      myStateIcon = newStateIcon;

      Image newIcon = myRawIcon;

      // Consulo: LayeredIcon/RowIcon -> ImageEffects
      if (myIsBase) {
        newIcon = ImageEffects.appendRight(getModifiedIcon(), newIcon);
      }

      if (myStateIcon != null) {
        newIcon = ImageEffects.appendRight(myStateIcon, newIcon);
      }

      setIcon(newIcon);
    }

    final CompositeAppearance oldText = myHighlightedText;

    myHighlightedText = new CompositeAppearance();
    TextAttributes classNameAttributes = null;
    if (myColor != null) {
      classNameAttributes = new TextAttributes(myColor, null, null, null, Font.PLAIN);
    }
    if (psiClass instanceof HaxeClass haxeClass) {
      // Consulo: Java's ClassPresentationUtil / JavaHierarchyUtil -> the Haxe class name and its file's package
      myHighlightedText.getEnding().addText(String.valueOf(haxeClass.getName()), classNameAttributes);
      myHighlightedText.getEnding().addText("  (" + HaxeResolveUtil.getPackageName(haxeClass.getContainingFile()) + ")", HierarchyNodeDescriptor.getPackageNameAttributes());
    }
    // Consulo: upstream also showed Java's PsiFunctionalExpression nodes; Haxe has none
    myName = myHighlightedText.getText();

    if (!Comparing.equal(myHighlightedText, oldText)) {
      changes = true;
    }
    return changes;
  }

  public static Image getModifiedIcon() {
    return PlatformIconGroup.hierarchyBase();
  }

  private @Nullable Image calculateState(final PsiClass psiClass) {
    final PsiMethod method = getMethod(psiClass, false);

    if (method != null) {
      return PlatformIconGroup.hierarchyMethoddefined();
    }

    if (myTreeStructure.isSuperClassForBaseClass(psiClass)) {
      return PlatformIconGroup.hierarchyMethodnotdefined();
    }

    // Was it implemented in any superclasses?
    final PsiMethod baseClassMethod = getMethod(psiClass, true);

    final boolean hasBaseImplementation = baseClassMethod != null;

    if (hasBaseImplementation ) {
      return PlatformIconGroup.hierarchyMethodnotdefined();
    }
    //else {
    //  Can't "return AllIcons.Hierarchy.ShouldDefineMethod;"
    //  because Haxe doesn't have Java's idea of abstract methods.
    //  (In Haxe, abstract refers to /adding/ to an existing class or type.)
    //}

    return null;
  }

}
