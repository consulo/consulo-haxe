package com.intellij.plugins.haxe.buildsystem.lime;

import consulo.module.Module;
import consulo.component.util.Iconable;
import com.intellij.plugins.haxe.buildsystem.ProjectXmlVocabulary;
import com.intellij.psi.xml.XmlFile;
import com.intellij.util.xml.DomFileDescription;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import javax.swing.Icon;

public class OpenflXmlFileDescription extends DomFileDescription<OpenflProjectXml> {

    public OpenflXmlFileDescription() {
        super(OpenflProjectXml.class, ProjectXmlVocabulary.ROOT_ELEMENT);
    }

    @Override
    public @Nullable Icon getFileIcon(@Iconable.IconFlags int flags) {
        return HaxeIcons.OPENFL_LOGO;
    }

    @Override
    public boolean isMyFile(XmlFile file, @Nullable Module module) {
        return LimeOpenFlUtil.isOpenFlFile(file);
    }
}
