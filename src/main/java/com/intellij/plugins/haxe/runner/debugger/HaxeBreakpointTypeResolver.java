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
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.execution.debug.breakpoint.XLineBreakpointType;
import consulo.execution.debug.breakpoint.XLineBreakpointTypeResolver;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.jspecify.annotations.Nullable;

/** Every line of a Haxe file takes a {@link HaxeBreakpointType}; the debug adapter verifies whether it carries code. */
@ExtensionImpl
public class HaxeBreakpointTypeResolver implements XLineBreakpointTypeResolver {
  @RequiredReadAction
  @Override
  public @Nullable XLineBreakpointType<?> resolveBreakpointType(Project project, VirtualFile file, int line) {
    return HaxeBreakpointType.getInstance();
  }

  @Override
  public FileType getFileType() {
    return HaxeFileType.INSTANCE;
  }
}
