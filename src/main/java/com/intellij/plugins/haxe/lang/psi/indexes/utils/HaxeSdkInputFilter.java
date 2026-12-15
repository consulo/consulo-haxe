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
package com.intellij.plugins.haxe.lang.psi.indexes.utils;

import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.language.psi.stub.DefaultFileTypeSpecificInputFilter;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

public class HaxeSdkInputFilter extends DefaultFileTypeSpecificInputFilter {
    public static HaxeSdkInputFilter INSTANCE = new HaxeSdkInputFilter();

    private HaxeSdkInputFilter() {
        super(HaxeFileType.INSTANCE);
    }

    @Override
    public boolean acceptInput(@Nullable Project project, VirtualFile file) {
        // ignore std stubs for different platforms
        return !"_std".equals(file.getParent().getName());
    }
}
