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
package com.intellij.plugins.haxe.ide.structure;

import consulo.ide.localize.IdeLocalize;
import consulo.fileEditor.structureView.StructureViewModel;
import consulo.language.editor.structureView.StructureViewModelBase;
import consulo.fileEditor.structureView.StructureViewTreeElement;
import consulo.fileEditor.structureView.tree.ActionPresentation;
import consulo.fileEditor.structureView.tree.ActionPresentationData;
import consulo.fileEditor.structureView.tree.Filter;
import consulo.fileEditor.structureView.tree.Sorter;
import consulo.fileEditor.structureView.tree.TreeElement;
import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.localize.LocalizeValue;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/**
 * @author: Fedor.Korotkov
 */
public class HaxeStructureViewModel extends StructureViewModelBase implements StructureViewModel.ElementInfoProvider {
  public HaxeStructureViewModel(PsiFile psiFile, @Nullable Editor editor) {
    super(psiFile, editor, new HaxeStructureViewElement(psiFile));
    withSorters(Sorter.ALPHA_SORTER, VISIBILITY_SORTER);
    withSuitableClasses(HaxeNamedComponent.class, HaxeClass.class);
  }

  @Override
  public boolean isAlwaysShowsPlus(StructureViewTreeElement element) {
    return false;
  }

  @Override
  public Filter[] getFilters() {
    return new Filter[]{ourFieldsFilter};
  }

  @Override
  public boolean isAlwaysLeaf(StructureViewTreeElement element) {
    final Object value = element.getValue();
    return value instanceof HaxeNamedComponent && !(value instanceof HaxeClass);
  }

  @Override
  public boolean shouldEnterElement(Object element) {
    return element instanceof HaxeClass;
  }


  private static final Filter ourFieldsFilter = new Filter() {
    public static final String ID = "SHOW_FIELDS";

    public boolean isVisible(TreeElement treeNode) {
      if (!(treeNode instanceof HaxeStructureViewElement structureViewElement)) return true;
      final PsiElement element = structureViewElement.getRealElement();

      if (HaxeComponentType.typeOf(element) == HaxeComponentType.FIELD) {
        return false;
      }

      return true;
    }

    public boolean isReverted() {
      return true;
    }

    public ActionPresentation getPresentation() {
      return new ActionPresentationData(
        HaxeBundle.message("action.structureview.show.fields"),
        null,
        PlatformIconGroup.nodesField()
      );
    }

    public String getName() {
      return ID;
    }
  };

  // Consulo: VisibilitySorter/AccessLevelProvider are Java plugin API; same ordering over HaxeStructureViewElement
  private static final Sorter VISIBILITY_SORTER = new Sorter() {
    public static final String ID = "VISIBILITY_SORTER";

    @Override
    public Comparator getComparator() {
      return (o1, o2) -> {
        int accessLevel1 = getAccessLevel(o1);
        int accessLevel2 = getAccessLevel(o2);
        if (accessLevel1 == accessLevel2) {
          return getSubLevel(o1) - getSubLevel(o2);
        }
        return accessLevel2 - accessLevel1;
      };
    }

    private static int getAccessLevel(Object element) {
      return element instanceof HaxeStructureViewElement viewElement ? viewElement.getAccessLevel() : -1;
    }

    private static int getSubLevel(Object element) {
      return element instanceof HaxeStructureViewElement viewElement ? viewElement.getSubLevel() : 0;
    }

    @Override
    public boolean isVisible() {
      return true;
    }

    @Override
    public ActionPresentation getPresentation() {
      return new ActionPresentationData(IdeLocalize.actionStructureviewSortByVisibility(),
                                        LocalizeValue.empty(),
                                        PlatformIconGroup.objectbrowserVisibilitysort());
    }

    @Override
    public String getName() {
      return ID;
    }
  };
}
