package com.intellij.plugins.haxe.ide.documentation.providers;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.document.util.TextRange;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.platform.backend.documentation.DocumentationTarget;
import com.intellij.platform.backend.documentation.LookupElementDocumentationTargetProvider;
import com.intellij.plugins.haxe.display.protocol.CompletionItem;
import com.intellij.plugins.haxe.ide.lookup.HaxeMetadataLookupElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

public class HaxeLookupElementDocumentationProvider implements LookupElementDocumentationTargetProvider {

    @Override
    public @Nullable DocumentationTarget documentationTarget(PsiFile psiFile, LookupElement element, int offset) {
        if(element instanceof  HaxeMetadataLookupElement lookupElement) {
            return new HaxeMetadataDocumentationTarget(psiFile, new TextRange(offset, offset), lookupElement);
        }
        // an item the compilation server offered (compiler-only completion)
        if (element.getObject() instanceof CompletionItem item) {
            VirtualFile file = psiFile.getOriginalFile().getVirtualFile();
            return file == null ? null : new HaxeCompilerCompletionDocumentationTarget(psiFile.getProject(), file, item);
        }
        return null;
    }
}
