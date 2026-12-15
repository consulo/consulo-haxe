/*
 * Copyright 2019 Eric Bishton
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
package com.intellij.plugins.haxe.ide.refactoring.rename;

import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.HaxeRefactoringBundle;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.editor.refactoring.event.RefactoringElementListener;
import consulo.language.editor.refactoring.rename.RenamePsiElementProcessor;
import consulo.usage.UsageInfo;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.MultiMap;
import consulo.localize.LocalizeValue;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import consulo.annotation.component.ExtensionImpl;
import consulo.project.Project;
import consulo.ui.MessageBoxBuilder;
import consulo.ui.MessageButtonRole;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.awt.Messages;

/**
 * Handle renaming of elements.  This class accomplishes two things: it ensures that the default
 * Java handling isn't used (which magically makes things work); and it deals with the vagaries
 * of the Haxe language.
 *
 * The trouble is that the Java handling can't be completely circumvented.  So, we still have to
 * deal with issues around renaming constructors.  There are comments interspersed where we are
 * dealing with it.
 */
@ExtensionImpl
public class HaxeRenameProcessor extends RenamePsiElementProcessor {
  public static int alsoRenameAnswer = Messages.YES;
  /**
   * Specifies whether a specific instance of an element can be
   * renamed.
   *
   * @param element Renaming candidate element instance.
   * @return true if the element can be renamed, false if not.
   */
  public static boolean canBeRenamed(PsiElement element) {
    if (element instanceof HaxeMethodPsiMixin) {
      return !((HaxeMethodPsiMixin)element).isConstructor();
    }
    if (element instanceof HaxeComponentName) {
      PsiElement parent = element.getParent();
      if (parent instanceof HaxeMethodPsiMixin) {
        return !((HaxeMethodPsiMixin)parent).isConstructor();
      }
    }

    return true;
  }


  public HaxeRenameProcessor() {
  }

  @Override
  public boolean canProcessElement(PsiElement element) {
    // NOTE: We should *NOT* use canBeRenamed() as part of this call.  Doing so
    //       will cause other (Java, Pom) renaming processors to be used instead.
    //       That causes renaming to appear to work, but with errors that get
    //       blamed on this plugin.

    return element.getLanguage().isKindOf(HaxeLanguage.INSTANCE);
  }



  @Override
  // Consulo: findReferences has no search-scope parameter
  public Collection<PsiReference> findReferences(PsiElement element,
                                                 boolean searchInCommentsAndStrings) {
    // To stop constructors from being renamed, this is the place where we would, ultimately, like to
    // prevent the inclusion of the constructor itself.  However, the RenameJavaClassProcessor *also*
    // tries to handle the rename and we can't preempt the constructor being included via that code path.

      return super.findReferences(element, searchInCommentsAndStrings);
  }


  @Nullable
  @Override
  public PsiElement substituteElementToRename(PsiElement element, @Nullable Editor editor) {

    // If the element selected is a "new" statement, then we really want to rename the class, not the constructor.
    if (element instanceof HaxeMethodDeclaration methodDeclaration) {
        if (methodDeclaration.isConstructor()) {
        return methodDeclaration.getContainingClass();
      }
    }

    // If the element cannot be renamed, then stop the process here. (Returning null does that.)
    //
    // Note: This will pre-empt the dialogs, which may be confusing to the user.  We could put up a
    // dialog or a message when we refuse to run.  However, *nothing* else does that when rename is
    // inappropriate.  It just quietly ignores the request.  The difference in most of those places
    // is that the Refactor->Rename menu item is greyed out, which we can't accomplish without
    // replacing the system-wide rename processor.  And we don't want to do that because we will
    // conflict with any other plugin that may want to do so.  (A chaining protocol would have been
    // nice here...)
    //
    if (!canBeRenamed(element)) {
      return null;
    }

    PsiElement substitute = super.substituteElementToRename(element, editor);
    return canBeRenamed(substitute) ? substitute : null;
  }

  @Override
  public void renameElement(PsiElement element,
                            String newName,
                            UsageInfo[] usages,
                            @Nullable RefactoringElementListener listener) throws IncorrectOperationException {
    // Here, the element is actually being renamed.  If it shouldn't be renamed, then we'll just skip it.
    // We have to do so, because the element to be renamed is still on the list of elements due to
    // the PomRenameProcessor stating that it could handle the rename after we've already substituted the
    // proper elements.  But since we are handling it anyway the PomRenameProcessor is cut out of the loop.
    if (canBeRenamed(element)) {
      super.renameElement(element, newName, usages, listener);
    }
  }



  @Override
  @RequiredUIAccess
  public void prepareRenaming(PsiElement element, String newName, Map<PsiElement, String> allRenames) {
    prepareRenaming(element, newName, allRenames, true);
  }

  @Override
  @RequiredUIAccess
  public CompletableFuture<?> prepareRenamingAsync(PsiElement element, String newName, Map<PsiElement, String> allRenames) {
    return prepareRenaming(element, newName, allRenames, false);
  }

  @RequiredUIAccess
  private CompletableFuture<?> prepareRenaming(PsiElement element, String newName, Map<PsiElement, String> allRenames, boolean answerNow) {
    PsiElement target = element instanceof HaxeComponentName componentName && componentName.getParent() instanceof HaxeClass haxeClass
                        ? haxeClass
                        : element;

    if (target instanceof HaxeModule haxeModule) {
      addRenameFile(allRenames, haxeModule, newName);
      HaxeClass mainClass = findMainClass(haxeModule);
      if(mainClass != null) {
        return answer(askRenameMain(mainClass, "module"), answerNow).thenAccept(response -> {
          if (response == Messages.YES) {
            addRenameMain(allRenames, mainClass, newName);
          }
          else if (response == Messages.CANCEL) {
            allRenames.clear();
            return;
          }
          super.prepareRenaming(target, newName, allRenames);
        });
      }
    }
    else  if(target instanceof HaxeFile haxeFile) {
      HaxeModule module = findModule(haxeFile);
      if(module != null) {
        addRenameModule(allRenames, module, newName);
        HaxeClass mainClass = findMainClass(module);
        if (mainClass != null) {
          return answer(askRenameMain(mainClass, "file"), answerNow).thenAccept(response -> {
            if (response == Messages.YES) {
              addRenameMain(allRenames, mainClass, dropFileExtension(newName));
            }
            else if (response == Messages.CANCEL) {
              allRenames.clear();
              return;
            }
            super.prepareRenaming(target, newName, allRenames);
          });
        }
      }
    } else if (target instanceof HaxeClass haxeClass) {
      if(isMainClass(haxeClass)) {
        HaxeModule module = findModule(haxeClass);
        boolean gotMembers = hasModuleMembers(module);
        if (gotMembers) {
          return answer(askRenameModule(module), answerNow).thenAccept(response -> {
            if (response == Messages.YES) {
              addRenameFile(allRenames, module, newName);
              addRenameModule(allRenames, module, newName);
              //TODO if answer is NO, then references might have to add module name to be correctly resolved
            }
            else if (response == Messages.CANCEL) {
              allRenames.clear();
              return;
            }
            super.prepareRenaming(target, newName, allRenames);
          });
        }else {
          // if no other module members are present, we also want to rename the file
          addRenameFile(allRenames, module, newName);
        }
      }
    }

    super.prepareRenaming(target, newName, allRenames);
    return CompletableFuture.completedFuture(null);
  }

  private static CompletableFuture<Integer> answer(CompletableFuture<Integer> question, boolean answerNow) {
    return answerNow ? CompletableFuture.completedFuture(question.getNow(Messages.NO)) : question;
  }

  @Override
  public void findExistingNameConflicts(PsiElement element,
                                        String newName,
                                        MultiMap<PsiElement, LocalizeValue> conflicts,
                                        Map<PsiElement, String> allRenames) {
    allRenames.forEach((psiElement, name) ->  findConflict(conflicts, psiElement, name));
  }


  private void findConflict(MultiMap<PsiElement, LocalizeValue> conflicts, PsiElement element, String newName) {
    if (element instanceof HaxeComponentName componentName) {
      element = componentName.getParent();
    }

    if (element instanceof HaxeClass haxeClass) {
      HaxeClassModel model = haxeClass.getModel();
      FullyQualifiedInfo info = model.getQualifiedInfo();
      if (info != null) {
        FullyQualifiedInfo newQname = info.withClassName(newName);
        HaxeClass resolvedClass = HaxeResolveUtil.findClassByQName(newQname.toString(), element);
        if (resolvedClass != null) {
          conflicts.putValue(resolvedClass, HaxeRefactoringBundle.messageValue("class.0.already.exists", newName));
        }
      }
    } else if (element instanceof HaxeMethod method) {
      HaxeMethodModel model = method.getModel();
      FullyQualifiedInfo info = model.getQualifiedInfo();
      if (info != null) {
        FullyQualifiedInfo newQname = info.withMemberName(newName);
        PsiElement resolved = HaxeResolveUtil.findClassOrMemberByQName(newQname.toString(), element);
        if (resolved instanceof HaxeMethod) {
          conflicts.putValue(resolved, HaxeRefactoringBundle.messageValue("method.0.already.exists", newName));
        }
      }
    } else if (element instanceof HaxePsiField field) {
      HaxeBaseMemberModel model = field.getModel();
      FullyQualifiedInfo info = model.getQualifiedInfo();
      if (info != null) {
        FullyQualifiedInfo newQname = info.withMemberName(newName);
        PsiElement resolved = HaxeResolveUtil.findClassOrMemberByQName(newQname.toString(), element);
        if (resolved instanceof HaxePsiField) {
          conflicts.putValue(resolved, HaxeRefactoringBundle.messageValue("field.0.already.exists", newName));
        }
      }
    }
  }






  @RequiredUIAccess
  private CompletableFuture<Integer> askRenameModule(HaxeModule module) {
    return ask(module.getProject(),
               HaxeRefactoringBundle.message("also.rename.module.title"),
               HaxeRefactoringBundle.message("also.rename.module.message"));
  }

  @RequiredUIAccess
  private CompletableFuture<Integer> askRenameMain(PsiElement mainClass, String type) {
    return ask(mainClass.getProject(),
               HaxeRefactoringBundle.message("also.rename.class.title"),
               HaxeRefactoringBundle.message("also.rename.class.message", type));
  }

  @RequiredUIAccess
  private static CompletableFuture<Integer> ask(Project project, String title, String message) {
    if(project.getApplication().isUnitTestMode()) {
      return CompletableFuture.completedFuture(alsoRenameAnswer);
    }
    return MessageBoxBuilder.<Integer>create()
      .asQuestion()
      .title(LocalizeValue.of(title))
      .text(LocalizeValue.of(message))
      .button(MessageButtonRole.YES, Messages.YES)
      .asDefaultButton()
      .button(MessageButtonRole.NO, Messages.NO)
      .button(MessageButtonRole.CANCEL, Messages.CANCEL)
      .asExitButton()
      .showAsync(project);
  }

  private void addRenameFile(Map<PsiElement, String> allRenames, HaxeModule haxeModule, String newName) {
    HaxeFile parentOfType = PsiTreeUtil.getStubOrPsiParentOfType(haxeModule, HaxeFile.class);
    String name = parentOfType.getName();
    int end = name.lastIndexOf(".");
    String fileExtension = name.substring(end);
    allRenames.put(parentOfType, newName + fileExtension);
  }

  private void addRenameMain(Map<PsiElement, String> allRenames, PsiElement mainClass, String newName) {
    allRenames.put(mainClass, newName);

  }
  private void addRenameModule(Map<PsiElement, String> allRenames, HaxeModule module, String newName) {
    allRenames.put(module, newName);
  }

  private String dropFileExtension(String newName) {
    int end = newName.lastIndexOf(".");
    return newName.substring(0, end);
  }

  private boolean hasModuleMembers(HaxeModule module) {
    if (module.getModel() instanceof HaxeModuleModel model) {
      for (HaxeModel haxeModel : model.getExposedMembers()) {
        PsiElement psi = haxeModel.getBasePsi();
        if (psi instanceof HaxeModuleFieldDeclaration || psi instanceof HaxeModuleMethodDeclaration) {
          return true;
        }
      }

      List<HaxeClassModel> classes = model.getClasses();
      classes.remove(model.getMainClass());
      return !classes.isEmpty();
    }
    return false;
  }

  private boolean isMainClass(HaxeClass haxeClass) {
    HaxeModule module = findModule(haxeClass);
    return findMainClass(module) == haxeClass;
  }

  private HaxeModule findModule(PsiElement element) {
    return PsiTreeUtil.getChildOfType(element.getContainingFile(), HaxeModule.class);
  }

  private HaxeClass findMainClass(HaxeModule haxeModule) {
    if(haxeModule.getModel() instanceof HaxeModuleModel model) {
      HaxeClassModel mainClass = model.getMainClass();
      if(mainClass != null) return mainClass.haxeClass;
    }
    return null;

  }
}
