package com.intellij.plugins.haxe.buildsystem.nmml;

import consulo.module.Module;
import consulo.component.util.Iconable;
import consulo.util.io.FileUtil;
import com.intellij.plugins.haxe.buildsystem.ProjectXmlVocabulary;
import consulo.xml.language.psi.XmlDocument;
import consulo.xml.language.psi.XmlFile;
import consulo.xml.language.psi.XmlTag;
import consulo.xml.dom.DomFileDescription;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import consulo.util.nodep.io.FileUtilRt;
import consulo.ui.image.Image;

public class NMMLFileDescription extends DomFileDescription<NmmlProjectXml> {

    public NMMLFileDescription() {
        super(NmmlProjectXml.class, ProjectXmlVocabulary.ROOT_ELEMENT);
    }

    @Override
    public @Nullable Image getFileIcon(@Iconable.IconFlags int flags) {
        return HaxeIcons.NMML_LOGO;
    }

    @Override
    public boolean isMyFile(XmlFile file, @Nullable Module module) {
        return isNmmlFile(file);
    }

    /** Any file under NME's extension with a {@code <project>} root, the rule the build-file scanner applies. */
    private static boolean isNmmlFile(XmlFile file) {
        XmlDocument document = file.getDocument();
        XmlTag root = document == null ? null : document.getRootTag();
        if (root == null) return false;
        return FileUtilRt.extensionEquals(file.getName(), NMMLFileType.DEFAULT_EXTENSION)
               && ProjectXmlVocabulary.ROOT_ELEMENT.equalsIgnoreCase(root.getLocalName());
    }
}
