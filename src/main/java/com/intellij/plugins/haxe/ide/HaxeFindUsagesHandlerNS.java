/*
 * Copyright 2017-2020 Eric Bishton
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
package com.intellij.plugins.haxe.ide;

import consulo.find.ui.AbstractFindUsagesDialog;
import consulo.find.FindUsagesHandler;
import consulo.find.FindUsagesOptions;
import consulo.application.ReadAction;
import consulo.application.util.ReadActionProcessor;
import consulo.application.progress.EmptyProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeMethodDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeNewExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeType;
import com.intellij.plugins.haxe.model.*;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.content.scope.SearchScope;
import consulo.language.psi.search.ReferencesSearch;
import consulo.usage.UsageInfo;
import consulo.util.collection.ArrayUtil;
import consulo.application.util.function.Processor;
import consulo.util.collection.SmartList;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Worker (super)class for HaxeFindUsagesHandler. (@see {@link FindUsagesHandler})
 *
 * Refactored out of HaxeFindUsageHandler so that the {@link HaxeFindUsagesHandler#processElementUsages}
 * method could have a different signature for legacy builds.
 */

public abstract class HaxeFindUsagesHandlerNS extends FindUsagesHandler {
  private static final String SETTER_PREFIX = "set_";
  private static final String GETTER_PREFIX = "get_";
  protected final PsiElement[] extraElementsToSearch;

  public HaxeFindUsagesHandlerNS(
    PsiElement psiElement,
    @Nullable PsiElement[] others) {
    super(psiElement);
    extraElementsToSearch = others != null ? others : PsiElement.EMPTY_ARRAY;
  }

  protected boolean processElementUsagesWorker(PsiElement element,
                                               Processor<UsageInfo> processor,
                                               FindUsagesOptions options) {
    final SearchScope scope = options.searchScope;

    final boolean searchText = options.isSearchForTextOccurrences && scope instanceof GlobalSearchScope;

    if (options.isUsages) {
      ReadActionProcessor<PsiReference> searchProcessor = null;
      PsiElement searchElement = element;
      boolean fastTrack = true;

      if (element instanceof HaxeMethodDeclaration) {
        final HaxeMethodDeclaration method = (HaxeMethodDeclaration)element;
        final HaxeMethodModel methodModel = method.getModel();
        final HaxeClassModel declaringClass = methodModel.getDeclaringClass();

        if (method.isConstructor()) {
          searchElement = declaringClass.haxeClass;
          searchProcessor = getConstructorSearchProcessor(processor);
          fastTrack = false;
        }
      }

      if (searchProcessor == null) {
        searchProcessor = getSimpleSearchProcessor(processor);
      }

      final ReferencesSearch.SearchParameters parameters =
        new ReferencesSearch.SearchParameters(searchElement, scope, false, fastTrack ? options.fastTrack : null);
      final ReadActionProcessor<PsiReference> finalSearchProcessor = searchProcessor;
      final boolean success = ProgressManager.getInstance().runProcess(() -> {
        return ReferencesSearch.search(parameters).forEach(finalSearchProcessor);
      }, new EmptyProgressIndicator());


      if (!success) return false;
    }

    if (searchText) {
      if (options.fastTrack != null) {
        options.fastTrack.searchCustom(consumer -> processUsagesInText(element, processor, (GlobalSearchScope)scope));
      } else {
        return processUsagesInText(element, processor, (GlobalSearchScope)scope);
      }
    }
    return true;
  }

  private static ReadActionProcessor<PsiReference> getSimpleSearchProcessor(Processor<? super UsageInfo> processor) {
    return new ReadActionProcessor<PsiReference>() {
      @Override
      public boolean processInReadAction(final PsiReference ref) {
        TextRange rangeInElement = ref.getRangeInElement();
        return processor
          .process(new UsageInfo(ref.getElement(), rangeInElement.getStartOffset(), rangeInElement.getEndOffset(), false));
      }
    };
  }

  private static ReadActionProcessor<PsiReference> getConstructorSearchProcessor(Processor<? super UsageInfo> processor) {
    return new ReadActionProcessor<PsiReference>() {
      @Override
      public boolean processInReadAction(PsiReference reference) {
        PsiElement refElement = reference.getElement();
        final PsiElement parent = refElement.getParent();
        if (parent instanceof HaxeType && parent.getParent() instanceof HaxeNewExpression) {
          TextRange rangeInElement = reference.getRangeInElement();
          processor.process(new UsageInfo(refElement, rangeInElement.getStartOffset(), rangeInElement.getEndOffset(), false));
        }
        return true;
      }
    };
  }

  @Nullable
  private static PsiElement[] tryGetProperty(HaxeMethodDeclaration method) {
    final HaxeMethodModel methodModel = method.getModel();
    final HaxeCommonMembersModel parentModel = methodModel.getDeclaringClass();
    if (parentModel == null) methodModel.getDeclaringModule();
    final String methodName = method.getName();

    HaxeMemberModel classField = null;

    if (parentModel != null){
      if (methodName.startsWith(GETTER_PREFIX)) {
        classField = parentModel.getField(methodName.substring(GETTER_PREFIX.length()), null);
      } else if (methodName.startsWith(SETTER_PREFIX)) {
        classField = parentModel.getField(methodName.substring(SETTER_PREFIX.length()), null);
      }
    }
    return classField == null ? null : new PsiElement[]{classField.getBasePsi()};
  }

  @Nullable
  private static PsiElement[] tryGetPropertyAccessMethods(HaxeFieldDeclaration field) {
    final HaxeFieldModel model = (HaxeFieldModel)field.getModel();
    final List<PsiElement> methods = new SmartList<>();
    final HaxeMethodModel setterMethod = model.getSetterMethod();
    final HaxeMethodModel getterMethod = model.getGetterMethod();

    if (setterMethod != null) methods.add(setterMethod.getBasePsi());
    if (getterMethod != null) methods.add(getterMethod.getBasePsi());

    return methods.isEmpty() ? null : methods.toArray(PsiElement.EMPTY_ARRAY);
  }

  @Override
  public AbstractFindUsagesDialog getFindUsagesDialog(boolean isSingleFile, boolean toShowInNewTab, boolean mustOpenInNewTab) {
    return super.getFindUsagesDialog(isSingleFile, toShowInNewTab, mustOpenInNewTab);
  }

  @Override
  public PsiElement[] getPrimaryElements() {
    // Return the element.  In Java, this checks for the named parameter in overriding methods (and lamdas) and adds them to to search scope.
    // See @{JavaFindUsagesProvider#getPrimaryElements}

    // We check for the presence of overriding methods, et cetera, before we create this handler.
    return ArrayUtil.mergeArrays(super.getPrimaryElements(), extraElementsToSearch);
  }

  @Override
  public PsiElement[] getSecondaryElements() {
    PsiElement[] secondaryElements = ReadAction.computeBlocking(() -> {
      if (getPsiElement() instanceof HaxeMethodDeclaration) {
        return HaxeFindUsagesHandlerNS.tryGetProperty((HaxeMethodDeclaration)getPsiElement());
      } else if (getPsiElement() instanceof HaxeFieldDeclaration &&
                 ((HaxeFieldDeclaration)getPsiElement()).getPropertyDeclaration() != null) {
        return HaxeFindUsagesHandlerNS.tryGetPropertyAccessMethods((HaxeFieldDeclaration)getPsiElement());
      }
      return null;
    });

    return secondaryElements == null ? super.getSecondaryElements() : secondaryElements;
  }
}
