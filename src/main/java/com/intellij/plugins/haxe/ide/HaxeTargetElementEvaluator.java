/*
 * Copyright 2017-2017 Ilya Malanin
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

/*
 * Copyright 2013-2026 consulo.io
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

import consulo.language.editor.TargetElementUtil;
import consulo.codeEditor.Editor;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.v2.display.HaxeGeneratedPreviewTarget;
import consulo.language.pom.PomTargetPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.TargetElementUtilExtender;
import consulo.annotation.access.RequiredReadAction;
import java.util.Set;

@ExtensionImpl
/**
 * Consulo: upstream's TargetElementEvaluatorEx2 maps onto {@link TargetElementUtilExtender} (application wide, so every
 * hook checks for Haxe first).
 */
public class HaxeTargetElementEvaluator implements TargetElementUtilExtender {
  @Nullable
  @Override
  @RequiredReadAction
  public PsiElement modifyReferenceOrReferencedElement(@Nullable PsiElement refElement,
                                                       PsiFile file,
                                                       Editor editor,
                                                       Set<String> flags,
                                                       int offset) {
    if (file.getLanguage() != HaxeLanguage.INSTANCE) {
      return refElement;
    }
    PsiReference ref = TargetElementUtil.findReference(editor, offset);
    if (refElement == null && ref != null) {
      refElement = ref.resolve();
    }

    if (ref != null && refElement != null) {
      if (refElement instanceof HaxeClass) {
        HaxeNewExpression newExpression = PsiTreeUtil.getParentOfType(ref.getElement(), HaxeNewExpression.class);
        if (newExpression != null) {
          // new expression resolves to constructor (HaxeResolver makes sure to find correct overload)
          return newExpression.resolve();
        }
      }
    }

    return refElement;
  }

  @Nullable
  @Override
  @RequiredReadAction
  public PsiElement getReferenceOrReferencedElement(PsiReference ref, Set<String> flags) {
    if (ref.getElement().getLanguage() != HaxeLanguage.INSTANCE) {
      return null;
    }
    return ref.resolve();
  }

  /**
   * Go-to-declaration navigates to a target's navigation element itself and
   * never calls its navigate(); a generated-code preview wrapper stays the
   * target, or the caret would land on the previewed declaration instead of
   * the preview opening.
   */
  @Nullable
  @Override
  public PsiElement getGotoDeclarationTarget(PsiElement element, @Nullable PsiElement navElement) {
    boolean previewWrapper = element instanceof PomTargetPsiElement wrapper && wrapper.getTarget() instanceof HaxeGeneratedPreviewTarget;
    // Consulo: null lets the next extender (and finally navElement) decide, as upstream's super call did
    return previewWrapper ? element : null;
  }
}
