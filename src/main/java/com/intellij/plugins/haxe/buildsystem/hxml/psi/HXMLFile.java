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
package com.intellij.plugins.haxe.buildsystem.hxml.psi;

import consulo.language.impl.psi.PsiFileBase;
import consulo.virtualFileSystem.fileType.FileType;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLFileType;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLLanguage;
import consulo.language.file.FileViewProvider;

import javax.swing.*;
import consulo.ui.image.Image;

public class HXMLFile extends PsiFileBase {
  public HXMLFile(FileViewProvider viewProvider) {
    super(viewProvider, HXMLLanguage.INSTANCE);
  }

  @Override
  public FileType getFileType() {
    return HXMLFileType.INSTANCE;
  }

  @Override
  public String toString() {
    return "HXML File";
  }

  @Override
  public Image getIcon(int flags) {
    return super.getIcon(flags);
  }
}