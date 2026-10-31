/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2019-2020 Eric Bishton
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

import consulo.language.editor.gutter.LineMarkerInfo;
import consulo.component.ProcessCanceledException;
import consulo.project.DumbService;
import consulo.language.psi.PsiElement;

import java.util.Collection;
import java.util.List;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
public class HaxeLineMarkerProvider extends HaxeLineMarkerProviderNS {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


    @Override
    public void collectSlowLineMarkers(List<? extends PsiElement> elements, Collection<? super LineMarkerInfo<?>> result) {
        if(elements.isEmpty()) return;

        DumbService dumbService = DumbService.getInstance(elements.getFirst().getProject());
        if (dumbService.isDumb()) {
            dumbService.waitForSmartMode();
            if(dumbService.isDumb()) throw  new ProcessCanceledException();
        }

        super.collectSlowLineMarkersWorker(elements, result);
    }

    @Override
    public boolean isDumbAware() {
        return false;
    }
}
