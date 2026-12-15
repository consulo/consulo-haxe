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
package com.intellij.plugins.haxe.ide.hierarchy.type;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyNodeDescriptor;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeExternClassDeclaration;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.colorScheme.TextAttributes;
import consulo.haxe.java.psi.PsiClass;
import consulo.language.editor.hierarchy.HierarchyNodeDescriptor;
import consulo.language.psi.PsiFile;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.util.CompositeAppearance;
import consulo.ui.image.ImageEffects;
import consulo.util.io.FileUtil;
import consulo.util.lang.Comparing;
import org.jspecify.annotations.Nullable;

import java.awt.*;

/**
 * Created by srikanthg on 12/30/14.
 */
final public class HaxeTypeHierarchyNodeDescriptor extends HaxeHierarchyNodeDescriptor {

  public HaxeTypeHierarchyNodeDescriptor(final Project project,
                                         final @Nullable HierarchyNodeDescriptor parentDescriptor,
                                         final PsiClass haxePsiClass,
                                         final boolean isBase) {
    super(project, parentDescriptor, haxePsiClass, isBase);
  }

  @Nullable
  @Override
  public PsiFile getContainingFile() {
    return super.getContainingFile();
  }

  // Consulo: the platform delete action asks the node itself
  @Override
  public boolean canBeDeleted() {
    return getHaxeClass() != null;
  }

  @Override
  public @Nullable String getQualifiedName() {
    HaxeClass haxeClass = getHaxeClass();
    return haxeClass != null ? haxeClass.getQualifiedName() : null;
  }

  @Override
  @RequiredUIAccess
  public final boolean update() {
    boolean changes = super.update();

    final HaxeClass haxePsiClass = getHaxeClass();

    if (haxePsiClass == null) {
      final String invalidPrefix = HaxeBundle.message("haxe.hierarchy.node.invalid.prefix");
      if (!myHighlightedText.getText().startsWith(invalidPrefix)) {
        myHighlightedText.getBeginning().addText(invalidPrefix, HierarchyNodeDescriptor.getInvalidPrefixAttributes());
      }
      return true;
    }

    if (changes && myIsBase) {
      // Consulo: LayeredIcon with the "modified" marker -> the platform's hierarchy base marker
      setIcon(ImageEffects.appendRight(PlatformIconGroup.hierarchyBase(), getIcon()));
    }

    final CompositeAppearance oldText = myHighlightedText;

    myHighlightedText = new CompositeAppearance();

    TextAttributes classNameAttributes = null;
    if (myColor != null) {
      classNameAttributes = new TextAttributes(myColor, null, null, null, Font.PLAIN);
    }

    final PsiFile psiFile = haxePsiClass.getContainingFile();
    final String noExtensionFilename = FileUtil.getNameWithoutExtension(psiFile.getName());
    final boolean isNonPrimaryClassOfTheFile = ((! (haxePsiClass instanceof HaxeExternClassDeclaration)) &&
                                                (! (noExtensionFilename.equals(haxePsiClass.getName()))) &&
                                                (HaxeResolveUtil.findComponentDeclaration(psiFile, noExtensionFilename) != null));

    String packageScopeStr = "";
    final String packageStr = HaxeResolveUtil.getPackageName(psiFile);
    if (! packageStr.equals("")) {
      packageScopeStr = "  (" + packageStr + ") ";
    }

    String fileScopeStr = ""; // for classes that are in a file that doesn't match their name, display filename too
    if (isNonPrimaryClassOfTheFile || "".equals(packageScopeStr)) {
      fileScopeStr = "  (" + psiFile + ") ";
    }

    myHighlightedText.getEnding().addText(haxePsiClass.getName(), classNameAttributes);
    myName = myHighlightedText.getText();
    myHighlightedText.getEnding().addText(packageScopeStr + fileScopeStr, HierarchyNodeDescriptor.getPackageNameAttributes());

    if (!Comparing.equal(myHighlightedText, oldText)) {
      changes = true;
    }
    return changes;
  }
}
