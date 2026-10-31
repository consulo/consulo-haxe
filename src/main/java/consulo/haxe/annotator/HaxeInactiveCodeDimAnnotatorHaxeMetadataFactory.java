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
package consulo.haxe.annotator;

import com.intellij.plugins.haxe.ide.annotator.color.HaxeInactiveCodeDimAnnotator;
import com.intellij.plugins.haxe.metadata.HaxeMetadataLanguage;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.AnnotatorFactory;

/**
 * Consulo: registers upstream's {@link HaxeInactiveCodeDimAnnotator} (plugin.xml {@code <annotator language="HaxeMetadata">}).
 */
@ExtensionImpl
public class HaxeInactiveCodeDimAnnotatorHaxeMetadataFactory implements AnnotatorFactory {
    @Override
    public Annotator createAnnotator() {
        return new HaxeInactiveCodeDimAnnotator();
    }

    @Override
    public Language getLanguage() {
        return HaxeMetadataLanguage.INSTANCE;
    }
}
