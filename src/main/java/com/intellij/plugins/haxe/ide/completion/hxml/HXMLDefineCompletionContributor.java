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
package com.intellij.plugins.haxe.ide.completion.hxml;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.pattern.PlatformPatterns;
import com.intellij.plugins.haxe.hxml.psi.HXMLDefine;
import com.intellij.plugins.haxe.hxml.psi.HXMLTypes;
import com.intellij.plugins.haxe.hxml.psi.HXMLValue;
import com.intellij.plugins.haxe.ide.HXMLCompletionItem;
import com.intellij.plugins.haxe.util.HaxeCompletionCache;
import consulo.language.util.ProcessingContext;
import lombok.CustomLog;

import java.util.List;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;


/**
 * Created by as3boyan on 19.11.14.
 */
@CustomLog
@ExtensionImpl
public class HXMLDefineCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HXMLLanguage.INSTANCE;
  }

  public HXMLDefineCompletionContributor() {


    // intelliJ 2018 and older
    extend(CompletionType.BASIC, PlatformPatterns.psiElement(HXMLTypes.VALUE).withParent(HXMLDefine.class), createProvider());
    // intelliJ 2019 and newer
    extend(CompletionType.BASIC, PlatformPatterns.psiElement().withParent(HXMLValue.class).withSuperParent(2, HXMLDefine.class), createProvider());
  }

  private CompletionProvider<CompletionParameters> createProvider() {
    return new CompletionProvider() {
      @Override
      public void addCompletions(CompletionParameters parameters,
                                    ProcessingContext context,
                                    CompletionResultSet result) {

        //VirtualFile file = parameters.getEditor().getVirtualFile();   // TODO use this when Android studio switches to 2023.x
        VirtualFile file = parameters.getOriginalFile().getVirtualFile();
        Project project = parameters.getEditor().getProject();
        if(project == null) {
          log.error("Unable to provide completion, Project is null");
          return;
        }
        Module module = ModuleUtilCore.findModuleForFile(file, project);

        final List<HXMLCompletionItem> defines = HaxeCompletionCache.getInstance(module).getDefines();

        for (int i = 0; i < defines.size(); i++) {
          HXMLCompletionItem completionItem = defines.get(i);
          result.addElement(LookupElementBuilder.create(completionItem.name).withTailText(" " + completionItem.description, true));
        }
      }
    };
  }
}
