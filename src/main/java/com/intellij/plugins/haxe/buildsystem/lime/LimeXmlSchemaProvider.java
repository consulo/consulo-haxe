package com.intellij.plugins.haxe.buildsystem.lime;

import consulo.module.Module;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiFile;
import consulo.xml.language.psi.XmlFile;
import consulo.xml.descriptor.XmlSchemaProvider;
import org.jspecify.annotations.Nullable;

import java.net.URL;
import consulo.annotation.component.ExtensionImpl;

// TODO: lime's config:<section> elements (config:android) carry an unbound prefix no schema can declare; they show as not allowed
@ExtensionImpl
public class LimeXmlSchemaProvider extends XmlSchemaProvider {
    @Override
    public XmlFile getSchema(String url, @Nullable Module module, PsiFile baseFile) {
        final URL resource = LimeXmlSchemaProvider.class.getResource("/schema/lime/lime-project.xsd");
        final VirtualFile fileByURL = VirtualFileUtil.findFileByURL(resource);
        PsiFile result = baseFile.getManager().findFile(fileByURL);
        if (result instanceof XmlFile) {
            return (XmlFile) result.copy();
        }
        return null;
    }

    @Override
    public boolean isAvailable(final XmlFile file) {
        return LimeOpenFlUtil.isLimeFamilyFile(file) || LimeOpenFlUtil.isLibraryIncludeFile(file);
    }
}
