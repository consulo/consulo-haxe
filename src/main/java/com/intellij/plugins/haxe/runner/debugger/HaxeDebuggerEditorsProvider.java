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
package com.intellij.plugins.haxe.runner.debugger;

import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.execution.debug.evaluation.XDebuggerEditorsProviderBase;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.virtualFileSystem.fileType.FileType;
import org.jspecify.annotations.Nullable;

/**
 * Watch, evaluate and breakpoint-condition editors: Haxe expression fragments in
 * the context of the suspended position, so completion and highlighting work.
 * <p>
 * Consulo: a reduced port - upstream's literal-value input marking for the Set
 * Value editor is not ported yet.
 */
public class HaxeDebuggerEditorsProvider extends XDebuggerEditorsProviderBase {
  @Override
  public FileType getFileType() {
    return HaxeFileType.INSTANCE;
  }

  @Override
  protected PsiFile createExpressionCodeFragment(Project project, String text, @Nullable PsiElement context, boolean isPhysical) {
    return HaxeElementGenerator.createExpressionCodeFragment(project, text, context, isPhysical);
  }
}
