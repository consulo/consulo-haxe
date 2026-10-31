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
package com.intellij.plugins.haxe.ide;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.xml.language.XMLLanguage;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.pattern.PlatformPatterns;
import consulo.xml.language.psi.pattern.XmlPatterns;
import com.intellij.plugins.haxe.haxelib.HaxelibCacheManager;
import consulo.language.psi.PsiElement;
import consulo.xml.language.psi.XmlTag;
import consulo.language.util.ProcessingContext;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Created by as3boyan on 15.11.14.
 */
@CustomLog
@ExtensionImpl
public class XmlHaxelibCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return XMLLanguage.INSTANCE;
  }


  public XmlHaxelibCompletionContributor() {

    extend(CompletionType.BASIC, PlatformPatterns.psiElement().inside(
             XmlPatterns.xmlAttributeValue().withParent(XmlPatterns.xmlAttribute("name"))
               .withSuperParent(2, XmlPatterns.xmlTag().withName("haxelib")).withLanguage(XMLLanguage.INSTANCE)),
           createNameCompletionProvider());
    extend(CompletionType.BASIC, PlatformPatterns.psiElement().inside(
             XmlPatterns.xmlAttributeValue().withParent(XmlPatterns.xmlAttribute("version"))
               .withSuperParent(2, XmlPatterns.xmlTag().withName("haxelib")).withLanguage(XMLLanguage.INSTANCE)),
           createVersionCompletionProvider());
  }

  private CompletionProvider<CompletionParameters> createVersionCompletionProvider() {
    return new CompletionProvider() {
      @Override
      public void addCompletions(CompletionParameters parameters,
                                    ProcessingContext context,
                                    CompletionResultSet result) {
        //VirtualFile file = parameters.getEditor().getVirtualFile();
        VirtualFile file = parameters.getOriginalFile().getVirtualFile();
        Project project = parameters.getEditor().getProject();
        if(project == null) {
          log.error("Unable to provide completion, Project is null");
          return;
        }

        String libName = extractLibName(parameters);
        if(libName == null) return; // if lib name not found do nothing

        Module moduleForFile = ModuleUtilCore.findModuleForFile(file, project);
        HaxelibCacheManager instance = HaxelibCacheManager.getInstance(moduleForFile);

        Set<String> availableVersions = instance.fetchAvailableVersions(libName);
        Set<String> installedVersions = instance.getInstalledLibraries().getOrDefault(libName, Set.of());
        availableVersions.removeAll(installedVersions); // avoid duplicates

        for (String libVersion : installedVersions) {
          result.addElement(LookupElementBuilder.create(libVersion).withTailText(" installed", true));
        }
        for (String libVersion : availableVersions) {
          result.addElement(LookupElementBuilder.create(libVersion).withTailText(" available at haxelib", true));
        }
      }
    };
  }

  @Nullable
  private static String extractLibName(CompletionParameters parameters) {
    PsiElement position = parameters.getOriginalPosition();
    while(!(position instanceof XmlTag tag)) {
      position = position.getParent();
      if(position == null) return null;
    }

    return tag.getAttribute("name").getValue();
  }

  private static CompletionProvider<CompletionParameters> createNameCompletionProvider() {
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
        Module moduleForFile = ModuleUtilCore.findModuleForFile(file, project);
        HaxelibCacheManager instance = HaxelibCacheManager.getInstance(moduleForFile);

        Set<String> available = instance.getAvailableLibraries().keySet();
        Set<String> installed = instance.getInstalledLibraries().keySet();

        List<LookupElementBuilder> installedSuggestions = installed.stream()
          .map(libName -> LookupElementBuilder.create(libName).withTailText(" installed", true))
          .toList();

        List<LookupElementBuilder> availableSuggestions = available.stream()
          .map(libName -> LookupElementBuilder.create(libName).withTailText(" available at haxelib", true))
          .toList();

        result.addAllElements(installedSuggestions);
        result.addAllElements(availableSuggestions);
      }
    };
  }
}
