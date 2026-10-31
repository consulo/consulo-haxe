/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2020 Eric Bishton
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
package com.intellij.plugins.haxe.lang;

import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.psi.HaxeRegularExpression;
import consulo.language.inject.InjectedLanguagePlaces;
import consulo.language.inject.LanguageInjector;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.annotation.component.ExtensionImpl;
import org.intellij.lang.regexp.RegExpLanguage;

/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
public class RegexLanguageInjector implements LanguageInjector {

  @Override
  public void injectLanguages(PsiLanguageInjectionHost host, InjectedLanguagePlaces injectionPlacesRegistrar) {
    if (host instanceof HaxeRegularExpression) {
      final String text = host.getText();
      final TextRange textRange = new TextRange(text.indexOf('/') + 1, text.lastIndexOf('/'));
      // Consulo: no EcmaScript regexp dialect here - plain RegExp
      injectionPlacesRegistrar.addPlace(RegExpLanguage.INSTANCE, textRange, null, null);
    }
  }
}
