package com.intellij.plugins.haxe.ide.documentation.providers;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxePsiToken;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataCompileTimeMeta;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataType;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.Language;
import consulo.language.editor.documentation.DocumentationProviderEx;
import consulo.language.editor.documentation.LanguageDocumentationProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

/**
 * Consulo: upstream implemented IntelliJ's DocumentationTargetProvider. Here the metadata under the caret becomes a
 * custom documentation element ({@link HaxeMetadataDocumentationTarget}) which {@link #generateDoc} renders.
 */
@ExtensionImpl
public class HaxeMetadataDocumentationProvider extends DocumentationProviderEx implements LanguageDocumentationProvider {

    @Override
    public Language getLanguage() {
        return HaxeLanguage.INSTANCE;
    }

    @Override
    public @Nullable PsiElement getCustomDocumentationElement(Editor editor,
                                                             PsiFile file,
                                                             @Nullable PsiElement contextElement,
                                                             int targetOffset) {
        if (file instanceof HaxeFile haxeFile) {
            return getHaxeCompileTimeMetadataDocs(targetOffset, haxeFile);
        }
        return null;
    }

    @Override
    public @Nullable String generateDoc(PsiElement element, @Nullable PsiElement originalElement) {
        if (element instanceof HaxeMetadataDocumentationTarget target) {
            return target.computeDocumentation();
        }
        return null;
    }

    private static @Nullable HaxeMetadataDocumentationTarget getHaxeCompileTimeMetadataDocs(int offset, HaxeFile haxeFile) {
        PsiElement elementAt = haxeFile.findElementAt(offset);
        if (elementAt instanceof HaxePsiToken token) {
            HaxeMetadataCompileTimeMeta parentOfType = PsiTreeUtil.getParentOfType(token, HaxeMetadataCompileTimeMeta.class);
            if (parentOfType != null) {
                HaxeMetadataType type = parentOfType.getType();
                if (type != null) {
                    return new HaxeMetadataDocumentationTarget(type, type.getText());
                }
            }
        }
        return null;
    }
}
