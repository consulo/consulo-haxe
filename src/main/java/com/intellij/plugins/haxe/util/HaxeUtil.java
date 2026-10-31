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
package com.intellij.plugins.haxe.util;

import consulo.application.ApplicationManager;
import consulo.ui.ModalityState;
import consulo.externalSystem.autoimport.ExternalSystemProjectTracker;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.application.progress.Task;
import consulo.project.Project;
import consulo.content.ContentIterator;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.ide.projectStructure.autoimport.HaxelibAutoImport;
import consulo.ide.impl.idea.util.FileContentUtil;
import consulo.language.psi.stub.FileBasedIndex;
import lombok.CustomLog;

import java.util.ArrayList;
import java.util.Collection;
import consulo.fileEditor.util.FileContentUtil;

/**
 * @author: Fedor.Korotkov
 */
@CustomLog
public class HaxeUtil {
  public static void reparseProjectFiles(final Project project, boolean invalidateBuildConfig) {
    if(project.isDisposed()) {
      log.warn("not going to reparse files - project Disposed");
      return;
    }

    if (invalidateBuildConfig) {
      ExternalSystemProjectTracker.getInstance(project).markDirty(HaxelibAutoImport.mySystemProjectId);
    }
    Task.Backgroundable task = new Task.Backgroundable(project, HaxeBundle.message("haxe.project.reparsing"), false) {
      public void run(ProgressIndicator indicator) {
        final Collection<VirtualFile> haxeFiles = new ArrayList<VirtualFile>();
        if (project.getBasePath() != null) {
          FileBasedIndex.getInstance().iterateIndexableFiles(new ContentIterator() {
            public boolean processFile(VirtualFile file) {
              if (HaxeFileType.INSTANCE == file.getFileType()) {
                haxeFiles.add(file);
              }
              return true;
            }
          }, project, indicator);
        }
        ApplicationManager.getApplication().invokeAndWait(new Runnable() {
          public void run() {
            if(project.isDisposed()) {
              log.warn("not going to reparse files - project Disposed");
              return;
            }
            FileContentUtil.reparseFiles(project, haxeFiles, !project.isDefault());
          }
        }, ModalityState.nonModal());
      }
    };
    ProgressManager.getInstance().run(task);
  }
}
