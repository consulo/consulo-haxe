package com.intellij.plugins.haxe.buildsystem.lime;

import consulo.module.Module;
import consulo.component.util.Iconable;
import com.intellij.plugins.haxe.buildsystem.ProjectXmlVocabulary;
import consulo.xml.language.psi.XmlFile;
import consulo.xml.dom.DomFileDescription;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import consulo.ui.image.Image;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class OpenflXmlFileDescription extends DomFileDescription<OpenflProjectXml> {

    public OpenflXmlFileDescription() {
        super(OpenflProjectXml.class, ProjectXmlVocabulary.ROOT_ELEMENT);
    }

    @Override
    public @Nullable Image getFileIcon(@Iconable.IconFlags int flags) {
        return HaxeIcons.OPENFL_LOGO;
    }

    @Override
    public boolean isMyFile(XmlFile file, @Nullable Module module) {
        return LimeOpenFlUtil.isOpenFlFile(file);
    }
}
