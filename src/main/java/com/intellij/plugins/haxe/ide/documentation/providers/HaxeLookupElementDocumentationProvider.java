package com.intellij.plugins.haxe.ide.documentation.providers;

import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.display.protocol.CompletionItem;
import com.intellij.plugins.haxe.ide.lookup.HaxeMetadataLookupElement;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.documentation.LanguageDocumentationProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

/**
 * Consulo: upstream implemented IntelliJ's LookupElementDocumentationTargetProvider. Here the lookup object (a
 * LookupElement's object is the element itself unless it says otherwise) becomes a fake documentation element that
 * {@link #generateDoc} renders.
 */
@ExtensionImpl
public class HaxeLookupElementDocumentationProvider implements LanguageDocumentationProvider {

    @Override
    public Language getLanguage() {
        return HaxeLanguage.INSTANCE;
    }

    @Override
    public @Nullable PsiElement getDocumentationElementForLookupItem(PsiManager psiManager, Object object, PsiElement element) {
        if(object instanceof  HaxeMetadataLookupElement lookupElement) {
            return new HaxeMetadataDocumentationTarget(element, lookupElement);
        }
        // an item the compilation server offered (compiler-only completion)
        if (object instanceof CompletionItem item) {
            PsiFile psiFile = element.getContainingFile();
            VirtualFile file = psiFile == null ? null : psiFile.getOriginalFile().getVirtualFile();
            return file == null ? null : new HaxeCompilerCompletionDocumentationTarget(element, file, item);
        }
        return null;
    }

    @Override
    public @Nullable String generateDoc(PsiElement element, @Nullable PsiElement originalElement) {
        if (element instanceof HaxeMetadataDocumentationTarget target) {
            return target.computeDocumentation();
        }
        if (element instanceof HaxeCompilerCompletionDocumentationTarget target) {
            return target.computeDocumentation();
        }
        return null;
    }
}
