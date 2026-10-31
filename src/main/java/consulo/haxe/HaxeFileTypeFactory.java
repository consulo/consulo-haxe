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
package consulo.haxe;

import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.buildsystem.haxelib.HaxelibJsonFileType;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLFileType;
import com.intellij.plugins.haxe.buildsystem.hxp.HxpFileType;
import com.intellij.plugins.haxe.buildsystem.nmml.NMMLFileType;
import consulo.annotation.component.ExtensionImpl;
import consulo.virtualFileSystem.fileType.FileNameMatcherFactory;
import consulo.virtualFileSystem.fileType.FileTypeConsumer;
import consulo.virtualFileSystem.fileType.FileTypeFactory;
import consulo.xml.language.XmlFileType;

/**
 * Consulo: the {@code <fileType>} registrations of upstream plugin.xml.
 */
@ExtensionImpl
public class HaxeFileTypeFactory extends FileTypeFactory {
    @Override
    public void createFileTypes(FileTypeConsumer consumer) {
        consumer.consume(HaxeFileType.INSTANCE, "hx");
        consumer.consume(NMMLFileType.INSTANCE, "nmml");
        consumer.consume(XmlFileType.INSTANCE, "lime");
        consumer.consume(HXMLFileType.INSTANCE, "hxml");
        consumer.consume(HxpFileType.INSTANCE, "hxp");
        consumer.consume(HaxelibJsonFileType.INSTANCE, FileNameMatcherFactory.getInstance().createExactFileNameMatcher("haxelib.json"));
    }
}
