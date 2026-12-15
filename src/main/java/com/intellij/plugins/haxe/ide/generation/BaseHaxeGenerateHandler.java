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
package com.intellij.plugins.haxe.ide.generation;

import consulo.language.editor.FileModificationService;
import consulo.language.editor.generation.ClassMember;
import consulo.language.editor.generation.MemberChooserBuilder;
import consulo.language.editor.action.LanguageCodeInsightActionHandler;
import consulo.application.ApplicationManager;
import consulo.undoRedo.CommandProcessor;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.localize.LocalizeValue;
import com.intellij.plugins.haxe.ide.HaxeNamedElementNode;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeClassDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.util.HaxeDebugLogUtil;

import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.ContainerUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * @author: Fedor.Korotkov
 */
public abstract class BaseHaxeGenerateHandler implements LanguageCodeInsightActionHandler {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public boolean isValidFor(Editor editor, PsiFile file) {
    return file instanceof HaxeFile;
  }

  @Override
  public void invoke(Project project, Editor editor, PsiFile file) {
    if (!FileModificationService.getInstance().prepareFileForWrite(file)) return;
    final HaxeClass haxeClass =
      PsiTreeUtil.getStubOrPsiParentOfType(file.findElementAt(editor.getCaretModel().getOffset()), HaxeClass.class);
    if (haxeClass == null) return;

    final List<HaxeNamedComponent> candidates = new ArrayList<HaxeNamedComponent>();
    collectCandidates(haxeClass, candidates);

    if (ApplicationManager.getApplication().isUnitTestMode()) {
      List<HaxeNamedElementNode> selectedElements = ContainerUtil.map(candidates, HaxeNamedElementNode::new);
      final BaseCreateMethodsFix createMethodsFix = createFix(haxeClass);
      doInvoke(project, editor, file, selectedElements, createMethodsFix);
    }
    else if (!candidates.isEmpty()) {
      // Consulo: the member chooser is shown asynchronously
      final MemberChooserBuilder<HaxeNamedElementNode> chooser =
        createMemberChooserDialog(project, haxeClass, candidates, getTitle());
      chooser.showAsync(project, dataHolder -> {
        List<ClassMember> members = dataHolder.getUserData(ClassMember.KEY_OF_LIST);
        List<HaxeNamedElementNode> selectedElements = new ArrayList<>();
        if (members != null) {
          for (ClassMember member : members) {
            if (member instanceof HaxeNamedElementNode node) selectedElements.add(node);
          }
        }
        // upstream keeps OK disabled while nothing is selected
        if (selectedElements.isEmpty()) return;
        final BaseCreateMethodsFix createMethodsFix = createFix(haxeClass);
        doInvoke(project, editor, file, selectedElements, createMethodsFix);
      });
    }
    else {
      final BaseCreateMethodsFix createMethodsFix = createFix(haxeClass);
      doInvoke(project, editor, file, Collections.emptyList(), createMethodsFix);
    }
  }

  protected void doInvoke(final Project project,
                          final Editor editor,
                          final PsiFile file,
                          final Collection<HaxeNamedElementNode> selectedElements,
                          final BaseCreateMethodsFix createMethodsFix) {
    Runnable runnable = new Runnable() {
      public void run() {
        createMethodsFix.addElementsToProcessFrom(selectedElements);
        createMethodsFix.beforeInvoke(project, editor, file);

        ApplicationManager.getApplication().runWriteAction(new Runnable() {
          public void run() {
            try {
              createMethodsFix.invoke(project, editor, file);
            }
            catch (IncorrectOperationException ex) {
              HaxeDebugLogUtil.getLogger(getClass().getName()).error(ex);
            }
          }
        });
      }
    };

    if (CommandProcessor.getInstance().getCurrentCommand() == null) {
      CommandProcessor.getInstance().executeCommand(project, runnable, getClass().getName(), null);
    }
    else {
      runnable.run();
    }
  }

  protected abstract BaseCreateMethodsFix createFix(HaxeClass haxeClass);

  protected abstract String getTitle();

  abstract void collectCandidates(HaxeClass aClass, List<HaxeNamedComponent> candidates);

  /**
   * Consulo: upstream's Swing getOptionsComponent() hook (overridden by no generator) maps onto
   * {@link MemberChooserBuilder#withOption} checkboxes, whose values come back in the chooser's data holder.
   */
  protected void addOptions(MemberChooserBuilder<HaxeNamedElementNode> builder,
                            HaxeClass haxeClass,
                            Collection<HaxeNamedComponent> candidates) {
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }

  protected MemberChooserBuilder<HaxeNamedElementNode> createMemberChooserDialog(final Project project,
                                                                                 final HaxeClass haxeClass,
                                                                                 final Collection<HaxeNamedComponent> candidates,
                                                                                 String title) {
    HaxeNamedElementNode[] nodes =
      ContainerUtil.map(candidates, HaxeNamedElementNode::new).toArray(new HaxeNamedElementNode[candidates.size()]);
    MemberChooserBuilder<HaxeNamedElementNode> builder = MemberChooserBuilder.create(nodes);
    builder.withMultipleSelection();
    builder.withTitle(LocalizeValue.of(title));
    // Consulo: no withEmptySelection(), so an empty choice is not accepted (upstream disables OK on it)
    addOptions(builder, haxeClass, candidates);
    return builder;
  }
}
