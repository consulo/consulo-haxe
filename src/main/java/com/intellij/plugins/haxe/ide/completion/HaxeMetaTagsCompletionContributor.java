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
package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.pattern.PlatformPatterns;
import com.intellij.plugins.haxe.ide.HXMLCompletionItem;
import com.intellij.plugins.haxe.ide.documentation.providers.HaxeMetadataDocumentations;
import com.intellij.plugins.haxe.ide.lookup.HaxeMetadataLookupElement;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.display.protocol.MetadataEntry;
import com.intellij.plugins.haxe.metadata.lexer.HaxeMetadataTokenTypes;
import com.intellij.plugins.haxe.util.HaxeCompletionCache;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerMetadataService;
import consulo.language.util.ProcessingContext;
import lombok.CustomLog;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import consulo.language.editor.completion.CompletionProvider;
import com.intellij.plugins.haxe.metadata.HaxeMetadataLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/**
 * Created by as3boyan on 15.11.14.
 */
@CustomLog
@ExtensionImpl
public class HaxeMetaTagsCompletionContributor extends CompletionContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeMetadataLanguage.INSTANCE;
  }

  public HaxeMetaTagsCompletionContributor() {
    extend(CompletionType.BASIC, PlatformPatterns.psiElement(HaxeMetadataTokenTypes.META_TYPE), new CompletionProvider() {
      @Override
      public void addCompletions(CompletionParameters parameters,
                                    ProcessingContext context,
                                    CompletionResultSet result) {

        VirtualFile file = parameters.getEditor().getVirtualFile();
        Project project = parameters.getEditor().getProject();
        if(project == null) {
          log.error("Unable to provide completion, Project is null");
          return;
        }
        Module module = ModuleUtilCore.findModuleForFile(file, project);

        final List<HXMLCompletionItem> metaTags = HaxeCompletionCache.getInstance(module).getMetaTags();

        Set<String> offered = new HashSet<>();
        if(!metaTags.isEmpty()) {
          for (HXMLCompletionItem completionItem : metaTags) {
            offered.add(completionItem.name);
            //check if we got complementary docs and use those if available, otherwise use compiler results.
            HaxeMetadataDocumentations.MetadataInfo docs = HaxeMetadataDocumentations.getDocsFor(completionItem.name);
            if (docs != null) {
              result.addElement(new HaxeMetadataLookupElement(docs));
            } else {
              String presentation = ":" + completionItem.name;
              String description = completionItem.description;
              result.addElement(new HaxeMetadataLookupElement(presentation, description, ""));
            }
          }
        } else {
          for (HaxeMetadataDocumentations.MetadataInfo docs : HaxeMetadataDocumentations.getDocs()) {
            offered.add(StringUtil.trimStart(docs.getMetadata(), ":"));
            result.addElement(new HaxeMetadataLookupElement(docs));
          }
        }

        // the compilation server's registry adds what the static sources miss:
        // version-specific built-ins and library-registered custom metadata
        List<MetadataEntry> registry = HaxeCompilerMetadataService.getInstance(project).entries(file);
        if (registry != null) {
          for (MetadataEntry entry : registry) {
            if (entry.internal() || !offered.add(entry.bareName())) continue;
            result.addElement(new HaxeMetadataLookupElement(":" + entry.bareName(), entry.doc(), ""));
          }
        }
      }
    });
  }
}
